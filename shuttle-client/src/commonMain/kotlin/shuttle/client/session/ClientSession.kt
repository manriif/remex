package shuttle.client.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import shuttle.ShuttleBinary
import shuttle.bytecode.Bytecode
import shuttle.client.fault.CatchableImpl
import shuttle.client.program.CompiledProgram
import shuttle.client.service.RegisteredService
import shuttle.codec.Decoder
import shuttle.codec.Encoder
import shuttle.codec.decode
import shuttle.codec.encode
import shuttle.codec.encodeCollection
import shuttle.message.MessageKind
import shuttle.message.asDecoderScope
import shuttle.message.asEncoderScope
import shuttle.service.CORE_SERVICE
import shuttle.transport.ClientConnection
import shuttle.transport.ClientTransport
import shuttle.utils.closeable.AtomicCloseableScope
import kotlin.coroutines.cancellation.CancellationException

// One connection after its handshake, with the programs installed through it.
internal class ClientSession private constructor(
    private val connection: ClientConnection,
    private val services: List<RegisteredService>
) : AtomicCloseableScope() {

    private val inboxes = mutableMapOf<Long, Channel<Incoming>>()
    private var failure: Throwable? = null
    private var nextInvocation = 0L
    private val mutex = Mutex()

    // Separate from the inboxes, so the reader never waits for an install to be sent.
    private val installed = mutableSetOf<Short>()
    private val installMutex = Mutex()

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
        val message: Decoder.Scope
    )

    suspend fun send(message: Encoder.Scope.() -> Unit) = connection.send {
        asEncoderScope().message()
    }

    // Answers a request the server made for an invocation.
    suspend fun reply(invocation: Long, request: Int, body: Encoder.Scope.() -> Unit) = send {
        MessageKind.encode(MessageKind.Reply)
        encodeLong(invocation)
        encodeInt(request)
        body()
    }

    // Sent once per session, before the first invocation of the program.
    suspend fun install(program: CompiledProgram<*, *, *>) = installMutex.withLock {
        if (installed.add(program.identifier)) {
            send {
                MessageKind.encode(MessageKind.Install)
                encodeShort(program.identifier)
                ShuttleBinary.encode(program.binary)
            }
        }
    }

    // Gives the block an invocation id and the messages the server sends for it.
    // A cancelled block cancels the invocation on the server, without any guarantee.
    suspend fun <R> exchange(block: suspend (id: Long, inbox: ReceiveChannel<Incoming>) -> R): R {
        val (id, inbox) = register()

        try {
            return block(id, inbox)
        } catch (cause: CancellationException) {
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
                MessageKind.encode(MessageKind.Cancel)
                encodeLong(id)
            }
        }
    }

    // A known fault, then its cause when there is one, down to the root cause.
    fun fault(message: Decoder.Scope): Throwable {
        val service = services[message.decodeShort().toInt()]
        // The server only sends concrete faults this client declared.
        val catchable = service.faults[message.decodeShort().toInt()] as? CatchableImpl.Concrete
            ?: error("The server sent an abstract fault")

        return catchable.reconstruct(message) {
            if (message.decodeBoolean()) fault(message) else null
        }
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
            dispatch(connection.receive().asDecoderScope())
        }
    }

    private suspend fun dispatch(message: Decoder.Scope) {
        val kind = MessageKind.decode(message)
        val id = message.decodeLong()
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

            try {
                connection.send { asEncoderScope().handshake(services) }
                accept(connection.receive().asDecoderScope())
            } catch (cause: Throwable) {
                connection.close()
                throw cause
            }

            val session = ClientSession(connection, services)
            coroutineScope.launch { session.read() }
            return session
        }

        // The bytecode version comes first, so an incompatible server stops before the rest.
        private fun Encoder.Scope.handshake(services: List<RegisteredService>) {
            encodeShort(Bytecode.VERSION)

            encodeCollection(services) { service ->
                encodeString(service.id)

                encodeCollection(service.functionSignatures) { signature ->
                    encodeString(signature.name)
                    encodeLong(signature.signature)
                }

                encodeCollection(service.faults) { fault ->
                    encodeString(fault.name)
                    encodeLong(fault.signature)

                    encodeCollection(ancestors(fault, services)) { ancestor ->
                        encodeString(services[ancestor.namespace.toInt()].id)
                        encodeString(ancestor.name)
                    }
                }
            }
        }

        // The ancestors of a fault, nearest first, so the server can check the hierarchy.
        // A parent is in the same service or in the core service.
        private fun ancestors(
            fault: CatchableImpl<*, *>,
            services: List<RegisteredService>
        ): List<CatchableImpl<*, *>> {
            val core = services.single { it.id == CORE_SERVICE }

            return generateSequence(fault) { child ->
                val parent = child.parent ?: return@generateSequence null
                val own = services[child.namespace.toInt()].faults

                own.firstOrNull { it.model == parent }
                    ?: core.faults.first { it.model == parent }
            }.drop(1).toList()
        }

        private fun accept(message: Decoder.Scope) {
            if (!message.decodeBoolean()) {
                error("The server refused the connection: ${message.decodeString()}")
            }
        }
    }
}
