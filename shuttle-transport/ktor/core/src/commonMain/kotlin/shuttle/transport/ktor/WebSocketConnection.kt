package shuttle.transport.ktor

import io.ktor.websocket.CloseReason
import io.ktor.websocket.DefaultWebSocketSession
import io.ktor.websocket.Frame
import io.ktor.websocket.FrameTooBigException
import io.ktor.websocket.WebSocketSession
import io.ktor.websocket.close
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ClosedReceiveChannelException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.io.Buffer
import kotlinx.io.readByteArray
import shuttle.transport.Connection
import shuttle.transport.ConnectionClosedException
import shuttle.transport.Sink
import shuttle.transport.Source
import shuttle.utils.closeable.AtomicCloseableScope

// A connection over successive WebSocket sessions, each message one binary frame. A message is
// kept until the other side acknowledges it, so when a socket drops, what it lost goes again
// over the next one and the connection goes on. Closing either side ends both, after the
// messages sent before.
public abstract class WebSocketConnection(public val token: ByteArray) :
    Connection,
    AtomicCloseableScope() {

    protected val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val mutex = Mutex()
    private val incoming = Channel<Buffer>(Channel.UNLIMITED)

    // What was sent and not acknowledged yet, the oldest first.
    private val unacknowledged = ArrayDeque<ByteArray>()

    // How many messages the other side received, then this side, then the count this side told.
    private var acknowledged = 0L
    private var received = 0L
    private var reported = 0L

    private var socket: WebSocketSession? = null

    // Whether the other side ended the connection, or it could not resume.
    private var ended = false

    // A flow waits a round trip for its credit, so a network needs a window larger than the
    // default. At 64, a round trip of 50 ms caps a flow near a thousand elements a second.
    override val flowWindow: Int
        get() = 1024

    override suspend fun send(message: Sink.() -> Unit) {
        val payload = FrameSink().use { it.apply(message).bytes.readByteArray() }

        val sending = mutex.withLock {
            if (closed || ended) {
                throw ConnectionClosedException()
            }

            check(unacknowledged.size < MAX_UNACKNOWLEDGED) {
                "The other side acknowledged none of the last $MAX_UNACKNOWLEDGED messages"
            }

            unacknowledged.addLast(payload)
            socket?.also { it.write(Frames.message(report(), payload)) }
        }

        if (sending == null) {
            lost()
        }
    }

    override suspend fun receive(): Source {
        if (closed) {
            throw ConnectionClosedException()
        }

        val bytes = try {
            incoming.receive()
        } catch (_: ClosedReceiveChannelException) {
            close()
            throw ConnectionClosedException()
        }

        return FrameSource(bytes)
    }

    // Tells the other side, then ends this one.
    override fun onClose() {
        incoming.close()

        scope.launch {
            val session = mutex.withLock { socket.also { socket = null } }

            session?.write(Frames.end())
            session?.close()
            scope.cancel()
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Sockets
    ///////////////////////////////////////////////////////////////////////////

    // What this side does when its socket dropped and the connection goes on.
    protected abstract fun lost()

    protected suspend fun received(): Long = mutex.withLock { received }

    // A socket carries the connection on, from what the other side received: the greeting
    // first, then what it missed. A former socket is closed, and its late frames dropped.
    protected suspend fun attach(
        session: WebSocketSession,
        peerReceived: Long,
        greeting: ((received: Long) -> Frame)? = null
    ) {
        val former = mutex.withLock {
            acknowledge(peerReceived)

            greeting?.let { session.write(it(received)) }
            unacknowledged.forEach { session.write(Frames.message(report(), it)) }

            socket.also { socket = session }
        }

        former?.close()
    }

    // Closes the socket without ending the connection, which resumes later over another.
    protected suspend fun detach() {
        val session = mutex.withLock { socket.also { socket = null } }
        session?.close()
    }

    // Reads the socket until it drops or the connection ends. A socket closed for a broken rule,
    // like a message too big, ends the connection instead of resuming.
    protected suspend fun read(session: WebSocketSession) {
        try {
            for (frame in session.incoming) {
                check(frame is Frame.Binary) { "Expected a binary frame" }

                val bytes = Buffer().apply { write(frame.data) }

                when (bytes.readByte()) {
                    Frames.MESSAGE -> deliver(session, bytes)
                    Frames.ACKNOWLEDGMENT -> mutex.withLock { acknowledge(bytes.readLong()) }
                    Frames.END -> return end()
                    else -> error("Expected a message, an acknowledgment or an end")
                }
            }

            if (session.violated()) {
                return end()
            }
        } catch (_: FrameTooBigException) {
            return end()
        } catch (_: Exception) {
            // A failing socket is a lost one, like a dropped one.
        } finally {
            withContext(NonCancellable) { dropped(session) }
        }
    }

    private suspend fun dropped(session: WebSocketSession) {
        val current = mutex.withLock { (socket === session).also { if (it) socket = null } }

        if (current && !closed && !ended) {
            lost()
        }
    }

    private suspend fun WebSocketSession.violated(): Boolean {
        val reason = (this as? DefaultWebSocketSession)?.closeReason?.await() ?: return false
        return reason.knownReason in Violations
    }

    // The other side ended the connection, or it could not resume. What arrived before is still
    // read.
    protected suspend fun end() {
        val session = mutex.withLock {
            ended = true
            socket.also { socket = null }
        }

        incoming.close()
        session?.close()
    }

    // A message of the current socket. The other side tells how many it received with it.
    private suspend fun deliver(session: WebSocketSession, bytes: Buffer) {
        val peerReceived = bytes.readLong()

        mutex.withLock {
            if (socket !== session) {
                return
            }

            acknowledge(peerReceived)
            received++
            incoming.trySend(bytes)

            if (received - reported >= ACKNOWLEDGE_EVERY) {
                session.write(Frames.acknowledgment(report()))
            }
        }
    }

    // Forgets the messages the other side received.
    private fun acknowledge(count: Long) {
        check(count >= acknowledged && count - acknowledged <= unacknowledged.size) {
            "The other side acknowledged messages never sent"
        }

        repeat((count - acknowledged).toInt()) { unacknowledged.removeFirst() }
        acknowledged = count
    }

    private fun report(): Long {
        reported = received
        return received
    }

    // A frame lost with its socket goes again over the next one. A socket that died cancels what
    // it was sending, which is no cancellation of this side.
    private suspend fun WebSocketSession.write(frame: Frame) {
        try {
            send(frame)
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
        }
    }
}

// The reasons a socket closes for a broken rule.
private val Violations = setOf(
    CloseReason.Codes.PROTOCOL_ERROR,
    CloseReason.Codes.CANNOT_ACCEPT,
    CloseReason.Codes.VIOLATED_POLICY,
    CloseReason.Codes.TOO_BIG
)

// A side acknowledges at least every so many messages, so the other forgets them.
private const val ACKNOWLEDGE_EVERY = 32

// A side whose messages the other stopped acknowledging fails past so many.
private const val MAX_UNACKNOWLEDGED = 65_536
