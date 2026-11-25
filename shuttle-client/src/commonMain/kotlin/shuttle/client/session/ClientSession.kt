package shuttle.client.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import shuttle.client.fault.CatchableImpl
import shuttle.client.fault.ancestors
import shuttle.client.fault.match
import shuttle.client.program.CompiledProgram
import shuttle.client.service.RegisteredService
import shuttle.internal.Protocol
import shuttle.internal.ShuttleBinary
import shuttle.internal.codec.decode
import shuttle.internal.codec.decodeList
import shuttle.internal.codec.encode
import shuttle.internal.codec.encodeCollection
import shuttle.internal.session.MessageKind
import shuttle.internal.session.Refusal
import shuttle.transport.ClientConnection
import shuttle.transport.ClientTransport
import shuttle.transport.Reader
import shuttle.transport.Writer
import shuttle.utils.closeable.AtomicCloseableScope
import shuttle.utils.concurrent.SingleConsumerQueue
import shuttle.utils.concurrent.SpinLock

// One connection after its handshake, with the programs installed through it.
// The resource session is the id the server stamps the resources it keeps for this one.
internal class ClientSession private constructor(
    private val connection: ClientConnection,
    private val services: List<RegisteredService>,
    val resourceSession: Long,
    private val scope: CoroutineScope
) : AtomicCloseableScope() {

    private val inboxes = mutableMapOf<Long, SingleConsumerQueue<Incoming>>()
    private var failure: Throwable? = null
    private var nextInvocation = 0L
    private val lock = SpinLock()

    // The programs installed, and those whose install left, which the next executions skip.
    // Installs wait for each other, so an execution never leaves before the install of its
    // program.
    private val installed = mutableMapOf<Short, CompiledProgram<*, *, *>>()
    private val sent = mutableSetOf<Short>()
    private val installMutex = Mutex()

    val flowWindow: Int
        get() = connection.flowWindow

    override fun onClose() = connection.close()

    ///////////////////////////////////////////////////////////////////////////
    // Events
    ///////////////////////////////////////////////////////////////////////////

    fun onActive() = connection.onActive()

    fun onIdle() = connection.onIdle()

    ///////////////////////////////////////////////////////////////////////////
    // Writing
    ///////////////////////////////////////////////////////////////////////////

    class Incoming(
        val kind: MessageKind,
        val message: Reader
    )

    suspend fun send(message: Writer.() -> Unit) = connection.send(message)

    // Best effort, the connection may be lost meanwhile. The server then closes it anyway.
    suspend fun release(id: Long) {
        if (closed) {
            return
        }

        val _ = runCatching {
            send {
                MessageKind.encode(Release)
                writeLong(id)
            }
        }
    }

    // Sent once per session, before the first invocation of the program: its hash, so a server
    // that knows it runs it without its binary crossing again.
    suspend fun install(program: CompiledProgram<*, *, *>) {
        val identifier = program.identifier

        if (lock.withLock { identifier in sent }) {
            return
        }

        installMutex.withLock {
            if (lock.withLock { installed.put(identifier, program) } == null) {
                send {
                    MessageKind.encode(Install)
                    writeShort(identifier)
                    writeByteArray(program.hash)
                }
            }

            lock.withLock { sent += identifier }
        }
    }

    // The binary of a program the server misses. Its executions wait for it on the server.
    private suspend fun installBinary(identifier: Short) {
        val program = lock.withLock { installed[identifier] }
            ?: error("The server misses program $identifier, which was never installed")

        send {
            MessageKind.encode(Binary)
            writeShort(identifier)
            ShuttleBinary.encode(program.binary)
        }
    }

    // Gives the block an invocation id and the messages the server sends for it.
    // A block leaving early, cancelled or failing, cancels the invocation on the server, without
    // any guarantee. The server ignores it for an invocation that already ended.
    suspend fun <R> exchange(
        block: suspend (id: Long, inbox: SingleConsumerQueue<Incoming>) -> R
    ): R {
        val (id, inbox) = register()

        try {
            return block(id, inbox)
        } catch (cause: Throwable) {
            withContext(NonCancellable) {
                cancel(id)
            }

            throw cause
        } finally {
            lock.withLock { inboxes.remove(id) }
        }
    }

    private fun register(): Pair<Long, SingleConsumerQueue<Incoming>> = lock.withLock {
        failure?.let { throw it }

        val id = nextInvocation++
        val inbox = SingleConsumerQueue<Incoming>()
        inboxes[id] = inbox
        id to inbox
    }

    private suspend fun cancel(id: Long) {
        if (closed) {
            return
        }

        // The connection may be lost meanwhile, there is nothing left to cancel then.
        val _ = runCatching {
            send {
                MessageKind.encode(Cancel)
                writeLong(id)
            }
        }
    }

    // The fault that fits a throwable, then its cause when there is one, down to the root cause.
    fun encodeFault(writer: Writer, throwable: Throwable) {
        services.match(throwable).encode(writer, this)

        val cause = throwable.cause
        writer.writeBoolean(cause != null)
        cause?.let { encodeFault(writer, it) }
    }

    // A known fault the program raised, then its cause when there is one, down to the root cause.
    // Each carries the source line the program raised it at, when the program has source
    // positions.
    fun fault(message: Reader, program: CompiledProgram<*, *, *>): Throwable {
        val origin = message.decodeList { readInt() }
        val service = services[message.readShort().toInt()]
        // The server only sends concrete faults this client declared.
        val catchable = service.faults[message.readShort().toInt()] as? CatchableImpl.Concrete
            ?: error("The server sent an abstract fault")

        val throwable = catchable.reconstruct(message) {
            if (message.readBoolean()) fault(message, program) else null
        }

        program.stackTrace(origin)?.let(throwable::addSuppressed)
        return throwable
    }

    ///////////////////////////////////////////////////////////////////////////
    // Reading
    ///////////////////////////////////////////////////////////////////////////

    // Every server message starts with its kind and its invocation id.
    // A message for an invocation that already ended is dropped.
    @Suppress("SuppressedCancellationException")
    private suspend fun read() {
        val cause = try {
            dispatchAll()
        } catch (cause: Throwable) {
            cause
        }

        close()

        lock.withLock {
            failure = cause
            inboxes.values.forEach { it.close(cause) }
            inboxes.clear()
        }
    }

    private suspend fun dispatchAll(): Nothing {
        while (true) {
            dispatch(connection.receive())
        }
    }

    // A missed program is sent apart, so the reader goes on meanwhile.
    private fun dispatch(message: Reader) {
        val kind = MessageKind.decode(message)
        val id = message.readLong()

        if (kind == ProgramMissing) {
            scope.launch {
                val _ = runCatching { installBinary(id.toShort()) }
            }

            return
        }

        val inbox = lock.withLock { inboxes[id] }
        // Only a failed session closes its inboxes, and its executions already fail.
        inbox?.add(Incoming(kind, message))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        suspend fun open(
            transport: ClientTransport,
            services: List<RegisteredService>,
            coroutineScope: CoroutineScope
        ): ClientSession {
            val connection = transport.connect()

            val resourceSession = try {
                connection.send { handshake(services) }
                accept(connection.receive(), services)
            } catch (cause: Throwable) {
                connection.close()
                throw cause
            }

            val session = ClientSession(connection, services, resourceSession, coroutineScope)
            coroutineScope.launch { session.read() }
            return session
        }

        ///////////////////////////////////////////////////////////////////////////
        // Handshake
        ///////////////////////////////////////////////////////////////////////////

        // The protocol version comes first, so an incompatible server stops before the rest.
        // A function or a fault is its signature, which holds its name and its wire types, and a
        // function its receiver too. An ancestor of a fault is its namespace and identifier.
        private fun Writer.handshake(services: List<RegisteredService>) {
            writeShort(Protocol.VERSION)

            encodeCollection(services) { service ->
                writeString(service.id)
                encodeCollection(service.functionSignatures) { writeLong(it.signature) }

                encodeCollection(service.faults) { fault ->
                    writeLong(fault.signature)

                    encodeCollection(services.ancestors(fault)) { ancestor ->
                        writeShort(ancestor.namespace)
                        writeShort(ancestor.identifier)
                    }
                }
            }
        }

        // The resource session of an accepted connection.
        private fun accept(message: Reader, services: List<RegisteredService>): Long {
            if (!message.readBoolean()) {
                val reason = services.reason(Refusal.decode(message))
                error("The server refused the connection: $reason")
            }

            return message.readLong()
        }

        // The server tells an entry by its place, this side names it.
        private fun List<RegisteredService>.reason(refusal: Refusal): String = when (refusal) {
            is Refusal.Reason -> refusal.text

            is Refusal.Function -> {
                val service = this[refusal.service.toInt()]
                val function = service.functionSignatures[refusal.function]
                val name = function.receiver?.let { "$it.${function.name}" } ?: function.name

                "Function $name of service ${service.id} is not offered, or has another " +
                        "signature on the server"
            }

            is Refusal.Fault -> {
                val service = this[refusal.service.toInt()]
                val fault = "Fault ${service.faults[refusal.fault].name} at ${refusal.fault}"

                if (refusal.offered) {
                    "$fault of service ${service.id} is another fault or has other fields on the " +
                            "server"
                } else {
                    "$fault of service ${service.id} is not offered"
                }
            }

            is Refusal.Ancestor -> {
                val service = this[refusal.service.toInt()]
                val fault = service.faults[refusal.fault]
                val ancestorService = this[refusal.ancestorService.toInt()]
                val ancestor = ancestorService.faults[refusal.ancestor.toInt()]

                "The ancestors of fault ${fault.name} of service ${service.id} changed, " +
                        "${ancestor.name} of service ${ancestorService.id} is missing or out " +
                        "of order"
            }
        }
    }
}
