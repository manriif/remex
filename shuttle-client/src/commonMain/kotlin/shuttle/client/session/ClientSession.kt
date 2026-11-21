package shuttle.client.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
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
import shuttle.transport.ClientConnection
import shuttle.transport.ClientTransport
import shuttle.transport.Reader
import shuttle.transport.Writer
import shuttle.utils.closeable.AtomicCloseableScope

// One connection after its handshake, with the programs installed through it.
// The resource session is the id the server stamps the resources it keeps for this one.
internal class ClientSession private constructor(
    private val connection: ClientConnection,
    private val services: List<RegisteredService>,
    val resourceSession: Long,
    private val scope: CoroutineScope
) : AtomicCloseableScope() {

    private val inboxes = mutableMapOf<Long, Channel<Incoming>>()
    private var failure: Throwable? = null
    private var nextInvocation = 0L
    private val mutex = Mutex()

    // Separate from the inboxes, so the reader never waits for an install to be sent.
    private val installed = mutableMapOf<Short, CompiledProgram<*, *, *>>()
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
    suspend fun install(program: CompiledProgram<*, *, *>) = installMutex.withLock {
        if (installed.put(program.identifier, program) == null) {
            send {
                MessageKind.encode(Install)
                writeShort(program.identifier)
                writeByteArray(program.hash)
                writeBoolean(false)
            }
        }
    }

    // The binary of a program the server misses. Its executions wait for it on the server.
    private suspend fun installBinary(identifier: Short) {
        val program = installMutex.withLock { installed[identifier] }
            ?: error("The server misses program $identifier, which was never installed")

        send {
            MessageKind.encode(Install)
            writeShort(identifier)
            writeByteArray(program.hash)
            writeBoolean(true)
            ShuttleBinary.encode(program.binary)
        }
    }

    // Gives the block an invocation id and the messages the server sends for it.
    // A block leaving early, cancelled or failing, cancels the invocation on the server, without
    // any guarantee. The server ignores it for an invocation that already ended.
    suspend fun <R> exchange(block: suspend (id: Long, inbox: ReceiveChannel<Incoming>) -> R): R {
        val (id, inbox) = register()

        try {
            return block(id, inbox)
        } catch (cause: Throwable) {
            withContext(NonCancellable) {
                cancel(id)
            }

            throw cause
        } finally {
            withContext(NonCancellable) {
                mutex.withLock { inboxes.remove(id) }
            }
        }
    }

    private suspend fun register(): Pair<Long, Channel<Incoming>> = mutex.withLock {
        failure?.let { throw it }

        val id = nextInvocation++
        val inbox = Channel<Incoming>(Channel.UNLIMITED)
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

        withContext(NonCancellable) {
            mutex.withLock {
                failure = cause
                inboxes.values.forEach { it.close(cause) }
                inboxes.clear()
            }
        }
    }

    private suspend fun dispatchAll(): Nothing {
        while (true) {
            dispatch(connection.receive())
        }
    }

    // A missed program is sent apart, so the reader goes on meanwhile.
    private suspend fun dispatch(message: Reader) {
        val kind = MessageKind.decode(message)
        val id = message.readLong()

        if (kind == ProgramMissing) {
            scope.launch {
                val _ = runCatching { installBinary(id.toShort()) }
            }

            return
        }

        val inbox = mutex.withLock { inboxes[id] }
        val _ = inbox?.trySend(Incoming(kind, message)) // TODO: maybe log failures ?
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
                accept(connection.receive())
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
        private fun Writer.handshake(services: List<RegisteredService>) {
            writeShort(Protocol.VERSION)

            encodeCollection(services) { service ->
                writeString(service.id)

                encodeCollection(service.functionSignatures) { signature ->
                    writeReceiver(signature.receiver)
                    writeString(signature.name)
                    writeLong(signature.signature)
                }

                encodeCollection(service.faults) { fault ->
                    writeString(fault.name)
                    writeLong(fault.signature)

                    encodeCollection(services.ancestors(fault)) { ancestor ->
                        writeString(services[ancestor.namespace.toInt()].id)
                        writeString(ancestor.name)
                    }
                }
            }
        }

        // The type a function belongs to, absent for a service function.
        private fun Writer.writeReceiver(receiver: String?) {
            writeBoolean(receiver != null)

            if (receiver != null) {
                writeString(receiver)
            }
        }

        // The resource session of an accepted connection.
        private fun accept(message: Reader): Long {
            if (!message.readBoolean()) {
                error("The server refused the connection: ${message.readString()}")
            }

            return message.readLong()
        }
    }
}
