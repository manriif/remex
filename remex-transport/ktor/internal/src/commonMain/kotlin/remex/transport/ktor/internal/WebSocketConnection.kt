package remex.transport.ktor.internal

import io.ktor.websocket.CloseReason
import io.ktor.websocket.DefaultWebSocketSession
import io.ktor.websocket.Frame
import io.ktor.websocket.FrameTooBigException
import io.ktor.websocket.WebSocketSession
import io.ktor.websocket.close
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ClosedReceiveChannelException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import remex.transport.Connection
import remex.transport.ConnectionClosedException
import remex.transport.Sink
import remex.transport.Source
import remex.utils.closeable.AtomicCloseableScope
import remex.utils.concurrent.DefaultDispatcher
import kotlin.coroutines.cancellation.CancellationException

// A side acknowledges at least every so many messages, or bytes, so the other forgets them.
private const val ACKNOWLEDGE_EVERY = 32
private const val ACKNOWLEDGE_BYTES = 1024 * 1024

// A side waits once the other leaves so many messages, or bytes, unacknowledged.
private const val MAX_UNACKNOWLEDGED = 65_536
private const val MAX_UNACKNOWLEDGED_BYTES = 16L * 1024 * 1024

/**
 * A connection over successive WebSocket sessions, each message one binary frame. A message is
 * kept until the other side acknowledges it, so when a socket drops, what it lost goes again
 * over the next one and the connection goes on. Closing either side ends both, after the
 * messages sent before.
 */
public abstract class WebSocketConnection(public val token: ByteArray) :
    Connection,
    AtomicCloseableScope() {

    protected val scope: CoroutineScope = CoroutineScope(SupervisorJob() + DefaultDispatcher)

    private val mutex = Mutex()
    private val incoming = Channel<FrameSource>(Channel.UNLIMITED)

    // What was sent and not acknowledged yet, the oldest first, and its size.
    private val unacknowledged = ArrayDeque<ByteArray>()
    private var unacknowledgedBytes = 0L

    // How many messages the other side received, then this side, then the count this side told,
    // with the bytes received since.
    private var acknowledged = 0L
    private var received = 0L
    private var reported = 0L
    private var unreportedBytes = 0L

    // The current socket, and how many carried the connection, the last one whose loss was told.
    private var socket: WebSocketSession? = null
    private var attached = 0L
    private var told = 0L

    // Whether the other side ended the connection, or it could not resume.
    private var ended = false

    // Changes when the other side acknowledges messages and when the connection ends, which wakes
    // the sends waiting for room.
    private val progress = MutableStateFlow(0L)

    // A flow waits a round trip for its credit, so a network needs a window larger than the
    // default. At 64, a round trip of 50 ms caps a flow near a thousand elements a second.
    override val flowWindow: Int
        get() = 1024

    // Waits while the other side has too much left to acknowledge, so a peer that stops
    // acknowledging makes this side wait instead of keeping all it sends.
    override suspend fun send(message: Sink.() -> Unit) {
        val payload = FrameSink().use { it.apply(message).toByteArray() }

        while (true) {
            val seen = progress.value

            if (mutex.withLock { queue(payload) }) {
                return
            }

            val _ = progress.first { it != seen }
        }
    }

    override suspend fun receive(): Source {
        if (closed) {
            throw ConnectionClosedException()
        }

        return try {
            incoming.receive()
        } catch (_: ClosedReceiveChannelException) {
            close()
            throw ConnectionClosedException()
        }
    }

    // Tells the other side, then ends this one.
    override fun onClose() {
        incoming.close()
        progress.update { it + 1 }

        scope.launch {
            val session = mutex.withLock {
                socket.also { socket = null }
            }

            session?.write(Frames.end())
            session?.close()
            scope.cancel()
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Sockets
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Called once per attachment when its socket dropped and the connection goes on. It must not
     * wait, since the connection is locked.
     */
    protected abstract fun lost(attachment: Long)

    protected suspend fun received(): Long = mutex.withLock { received }

    /**
     * Tells whether another socket carried the connection since the attachment [after] was lost.
     */
    protected suspend fun resumed(after: Long): Boolean = mutex.withLock { attached > after }

    /**
     * Carries the connection on over a socket, from what the other side received: the greeting
     * first, then what it missed. A former socket is closed, and its late frames are dropped.
     */
    protected suspend fun attach(
        session: WebSocketSession,
        peerReceived: Long,
        greeting: ((received: Long) -> Frame)? = null
    ) {
        val former = mutex.withLock {
            acknowledge(peerReceived)
            attached++

            greeting?.let { session.write(it(received)) }
            unacknowledged.forEach { session.write(Frames.message(report(), it)) }

            socket.also { socket = session }
        }

        former?.close()
    }

    /**
     * Closes the socket without ending the connection, which resumes later over another.
     */
    protected suspend fun detach() {
        val session = mutex.withLock { socket.also { socket = null } }
        session?.close()
    }

    /**
     * Reads the socket until it drops or the connection ends. A socket closed for a broken rule,
     * like a message too big, ends the connection instead of resuming.
     */
    protected suspend fun read(session: WebSocketSession) {
        try {
            for (frame in session.incoming) {
                check(frame is Frame.Binary) { "Expected a binary frame" }

                val bytes = FrameSource(frame.data)

                when (bytes.readByte()) {
                    Frames.MESSAGE -> deliver(session, bytes)
                    Frames.ACKNOWLEDGMENT -> mutex.withLock { acknowledge(bytes.readVarLong()) }
                    Frames.END -> return end()
                    else -> error("Expected a message, an acknowledgment or an end")
                }
            }

            if (session.violated()) {
                return end()
            }
        } catch (_: FrameTooBigException) {
            return end()
        } catch (cause: CancellationException) {
            throw cause
        } catch (_: Exception) {
            // A failing socket is a lost one, like a dropped one.
        } finally {
            withContext(NonCancellable) { dropped(session) }
        }
    }

    private suspend fun dropped(session: WebSocketSession) = mutex.withLock {
        if (socket === session) {
            socket = null
            tell()
        }
    }

    private suspend fun WebSocketSession.violated(): Boolean {
        val reason = (this as? DefaultWebSocketSession)?.closeReason?.await() ?: return false
        return reason.knownReason in Violations
    }

    /**
     * Ends the connection, which the other side ended or which could not resume. What arrived
     * before is still read.
     */
    protected suspend fun end() {
        val session = mutex.withLock {
            ended = true
            incoming.close()
            progress.update { it + 1 }

            socket.also { socket = null }
        }

        session?.close()
    }

    // Keeps the payload and sends it over the current socket, unless the window is full.
    private suspend fun queue(payload: ByteArray): Boolean {
        if (closed || ended) {
            throw ConnectionClosedException()
        }

        if (full(payload.size)) {
            return false
        }

        unacknowledged.addLast(payload)
        unacknowledgedBytes += payload.size

        val current = socket

        if (current == null) {
            tell()
        } else {
            current.write(Frames.message(report(), payload))
        }

        return true
    }

    // A message larger than the window still leaves once what waits for an acknowledgment is
    // below what the other side acknowledges at once, so a send never waits forever.
    private fun full(size: Int): Boolean =
        unacknowledged.size >= MAX_UNACKNOWLEDGED ||
            unacknowledgedBytes >= ACKNOWLEDGE_BYTES &&
            unacknowledgedBytes + size > MAX_UNACKNOWLEDGED_BYTES

    // Tells once that the socket of the current attachment is lost, unless the connection ended.
    private fun tell() {
        if (told != attached && !closed && !ended) {
            told = attached
            lost(attached)
        }
    }

    // A message of the current socket. The other side tells how many it received with it.
    private suspend fun deliver(session: WebSocketSession, bytes: FrameSource) {
        val peerReceived = bytes.readVarLong()

        mutex.withLock {
            if (socket !== session) {
                return
            }

            acknowledge(peerReceived)
            received++
            unreportedBytes += bytes.remaining

            incoming.trySend(bytes)

            if (received - reported >= ACKNOWLEDGE_EVERY || unreportedBytes >= ACKNOWLEDGE_BYTES) {
                session.write(Frames.acknowledgment(report()))
            }
        }
    }

    // Forgets the messages the other side received.
    private fun acknowledge(count: Long) {
        check(count >= acknowledged && count - acknowledged <= unacknowledged.size) {
            "The other side acknowledged messages never sent"
        }

        if (count == acknowledged) {
            return
        }

        repeat((count - acknowledged).toInt()) {
            unacknowledgedBytes -= unacknowledged.removeFirst().size
        }

        acknowledged = count
        progress.update { it + 1 }
    }

    private fun report(): Long {
        reported = received
        unreportedBytes = 0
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
