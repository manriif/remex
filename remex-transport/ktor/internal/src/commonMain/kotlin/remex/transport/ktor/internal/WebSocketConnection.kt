/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.transport.ktor.internal

import io.ktor.websocket.CloseReason
import io.ktor.websocket.DefaultWebSocketSession
import io.ktor.websocket.Frame
import io.ktor.websocket.FrameTooBigException
import io.ktor.websocket.WebSocketSession
import io.ktor.websocket.close
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import remex.transport.Connection
import remex.transport.ConnectionClosedException
import remex.transport.Sink
import remex.transport.Source
import remex.utils.closeable.AtomicCloseableScope
import remex.utils.concurrent.DefaultDispatcher
import remex.utils.concurrent.SpinLock
import kotlin.concurrent.Volatile
import kotlin.coroutines.cancellation.CancellationException

// A side acknowledges at least every so many messages, or bytes, so the other forgets them.
private const val ACKNOWLEDGE_EVERY = 32
private const val ACKNOWLEDGE_BYTES = 1024 * 1024

// A side waits once the other leaves so many messages, or bytes, unacknowledged.
private const val MAX_UNACKNOWLEDGED = 65_536
private const val MAX_UNACKNOWLEDGED_BYTES = 16L * 1024 * 1024

// The most room that a message gets at first, from the size of the one before it.
private const val MAX_ROOM = 64 * 1024

/**
 * A connection over successive WebSocket sessions, each message one binary frame. A message is
 * kept until the other side acknowledges it, so when a socket drops, what it lost goes again
 * over the next one and the connection goes on. Closing either side ends both, after the
 * messages sent before.
 *
 * Its state is behind a lock that nothing waits under. A send only adds its frame to those of the
 * socket, which one coroutine writes in order, the small messages that wait together as one frame.
 * So a socket that is slow to take its frames never keeps the frames that arrive from being read,
 * and a sender that is cancelled leaves no frame half sent.
 */
public abstract class WebSocketConnection(public val token: ByteArray) :
    Connection,
    AtomicCloseableScope() {

    protected val scope: CoroutineScope = CoroutineScope(SupervisorJob() + DefaultDispatcher)

    private val lock = SpinLock()

    // What arrived and was not received yet, and what tells the receiver of it.
    private val incoming = ArrayDeque<FrameSource>()
    private val arrived = Signal()

    // What was sent and not acknowledged yet, each the frame of its message, the oldest first,
    // and its size.
    private val unacknowledged = ArrayDeque<ByteArray>()
    private var unacknowledgedBytes = 0L

    // How many messages the other side received, then this side, then the count this side told,
    // with the bytes received since. A sender reads the count of this side without the lock.
    private var acknowledged = 0L

    @Volatile
    private var received = 0L

    private var reported = 0L
    private var unreportedBytes = 0L

    // The current socket, and how many carried the connection, the last one whose loss was told.
    private var socket: Attachment? = null
    private var attached = 0L
    private var told = 0L

    // Whether the other side ended the connection, or it could not resume.
    private var ended = false

    // Changes when the other side acknowledges messages and when the connection ends, which wakes
    // the sends waiting for room.
    private val progress = MutableStateFlow(0L)

    // The size of the last message, which the next one has room for at first.
    private var room = INITIAL_CAPACITY

    // A flow waits a round trip for its credit, so a network needs a window larger than the
    // default. At 64, a round trip of 50 ms caps a flow near a thousand elements a second.
    override val flowWindow: Int
        get() = 1024

    // The values are written straight into the frame, which the count that this side received
    // ends. It waits while the other side has too much left to acknowledge, so a peer that stops
    // acknowledging makes this side wait instead of keeping all it sends.
    override suspend fun send(message: Sink.() -> Unit) {
        val sink = FrameSink(room)

        sink.writeByte(Frames.MESSAGE)
        sink.use(message)

        val count = received
        val frame = sink.toMessage(count)

        room = frame.size.coerceIn(INITIAL_CAPACITY, MAX_ROOM)

        while (true) {
            val seen = progress.value

            if (queue(frame, count)) {
                return
            }

            val _ = progress.first { it != seen }
        }
    }

    override suspend fun receive(): Source {
        if (closed) {
            throw ConnectionClosedException()
        }

        while (true) {
            var over = false

            val source = lock.withLock {
                incoming.removeFirstOrNull().also { over = it == null && (closed || ended) }
            }

            when {
                source != null -> return source

                over -> {
                    close()
                    throw ConnectionClosedException()
                }

                else -> arrived.await()
            }
        }
    }

    // Tells the other side, after what was sent before, then ends this one.
    override fun onClose() {
        val attachment = lock.withLock {
            socket.also {
                it?.frames?.addLast(Frames.end())
                socket = null
            }
        }

        arrived.raise()
        progress.update { it + 1 }

        scope.launch {
            attachment?.finish()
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

    protected fun received(): Long = received

    /**
     * Tells whether another socket carried the connection since the attachment [after] was lost.
     */
    protected fun resumed(after: Long): Boolean = lock.withLock { attached > after }

    /**
     * Carries the connection on over a socket, from what the other side received: the greeting
     * first, then what it missed. A former socket is closed, and its late frames are dropped.
     * A connection that ended meanwhile ends the socket instead.
     */
    protected suspend fun attach(
        session: WebSocketSession,
        peer: Handshake,
        greeting: ((received: Long) -> Frame)? = null
    ) {
        var progressed = false
        var former: Attachment? = null

        // The attachment comes after the count of the other side is checked, so a refused socket
        // leaves no writer behind.
        val attachment = lock.withLock {
            if (closed || ended) {
                return@withLock null
            }

            progressed = acknowledge(peer.received)
            attached++
            former = socket

            Attachment(session, peer.maxFrame).also { attachment ->
                greeting?.let { attachment.frames.addLast(it(report()).data) }
                attachment.frames.addAll(unacknowledged)

                socket = attachment
            }
        }

        if (attachment == null) {
            return refuse(session)
        }

        attachment.start()
        former?.stop()

        if (progressed) {
            progress.update { it + 1 }
        }
    }

    // A socket that died cancels what it was sending, which is no cancellation of this side.
    private suspend fun refuse(session: WebSocketSession) {
        try {
            session.sendEnd()
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
        }

        session.close()
    }

    /**
     * Closes the socket, after what was sent before, without ending the connection, which resumes
     * later over another.
     */
    protected suspend fun detach() {
        lock.withLock { socket.also { socket = null } }?.finish()
    }

    /**
     * Reads the socket until it drops or the connection ends. A socket closed for a broken rule,
     * like a message too big, ends the connection instead of resuming.
     */
    protected suspend fun read(session: WebSocketSession) {
        try {
            for (frame in session.incoming) {
                check(frame is Frame.Binary) { "Expected a binary frame" }

                val data = frame.data
                check(data.isNotEmpty()) { "Expected a frame with its type" }

                when (data[0]) {
                    Frames.MESSAGE -> deliver(session, Frames.message(data))
                    Frames.BATCH -> Frames.batch(data) { deliver(session, it) }
                    Frames.ACKNOWLEDGMENT -> acknowledged(FrameSource(data, 1).readVarLong())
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

    private suspend fun dropped(session: WebSocketSession) {
        val attachment = lock.withLock {
            socket?.takeIf { it.session === session }?.also {
                socket = null
                tell()
            }
        }

        attachment?.stop()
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
        val attachment = lock.withLock {
            ended = true
            socket.also { socket = null }
        }

        arrived.raise()
        progress.update { it + 1 }
        attachment?.stop()
    }

    // Keeps the frame and gives it to the current socket, unless the window is full.
    private fun queue(frame: ByteArray, count: Long): Boolean {
        val attachment = lock.withLock {
            if (closed || ended) {
                throw ConnectionClosedException()
            }

            if (full(frame.size)) {
                return false
            }

            unacknowledged.addLast(frame)
            unacknowledgedBytes += frame.size

            // The frame tells the count that it was built with, which may be a message late.
            if (count > reported) {
                reported = count
                unreportedBytes = 0
            }

            socket?.also { it.frames.addLast(frame) } ?: run {
                tell()
                null
            }
        }

        attachment?.wake()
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

    // A message of the current socket, which tells how many its sender received.
    private fun deliver(session: WebSocketSession, message: Message) {
        var progressed = false
        var acknowledging: Attachment? = null

        lock.withLock {
            val current = socket?.takeIf { it.session === session } ?: return

            progressed = acknowledge(message.received)
            received++
            unreportedBytes += message.source.remaining
            incoming.addLast(message.source)

            if (received - reported >= ACKNOWLEDGE_EVERY || unreportedBytes >= ACKNOWLEDGE_BYTES) {
                current.frames.addLast(Frames.acknowledgment(report()))
                acknowledging = current
            }
        }

        arrived.raise()
        acknowledging?.wake()

        if (progressed) {
            progress.update { it + 1 }
        }
    }

    private fun acknowledged(count: Long) {
        if (lock.withLock { acknowledge(count) }) {
            progress.update { it + 1 }
        }
    }

    // Forgets the messages the other side received, and tells whether it forgot any. A count
    // below the last one comes with a message sent again, which keeps the count of its first
    // sending.
    private fun acknowledge(count: Long): Boolean {
        if (count <= acknowledged) {
            return false
        }

        check(count - acknowledged <= unacknowledged.size) {
            "The other side acknowledged messages never sent"
        }

        repeat((count - acknowledged).toInt()) {
            unacknowledgedBytes -= unacknowledged.removeFirst().size
        }

        acknowledged = count
        return true
    }

    private fun report(): Long {
        reported = received
        unreportedBytes = 0
        return received
    }

    ///////////////////////////////////////////////////////////////////////////
    // Attachment
    ///////////////////////////////////////////////////////////////////////////

    // A socket that carries the connection, with the frames that wait for it, which one coroutine
    // writes in order.
    private inner class Attachment(val session: WebSocketSession, maxFrame: Long) {

        /**
         * The frames to write, each as its bytes, under the lock of the connection.
         */
        val frames = ArrayDeque<ByteArray>()

        // A batch fits in a frame that the other side takes.
        private val maxBatch = minOf(maxFrame, MAX_BATCH.toLong()).toInt()

        private val waiting = Signal()
        private var finishing = false

        // Lazy, so that stopping or finishing an attachment that did not start yet finds its job.
        // It runs where it is woken, so a frame that waits alone leaves without a dispatch.
        private val writer = scope.launch(Dispatchers.Unconfined, CoroutineStart.LAZY) { write() }

        fun start() {
            val _ = writer.start()
        }

        /**
         * Tells the writer of frames added since it last looked, once the lock is released.
         */
        fun wake() = waiting.raise()

        // A frame lost with its socket goes again over the next one, so a socket that fails ends
        // the writing. A socket that died cancels what it was sending, which is no cancellation
        // of this side.
        private suspend fun write() {
            val taken = ArrayList<ByteArray>()

            try {
                while (true) {
                    var done = false

                    lock.withLock {
                        take(taken)
                        done = taken.isEmpty() && finishing
                    }

                    when {
                        taken.isNotEmpty() -> {
                            session.send(Frames.framed(taken))
                            taken.clear()

                            // It goes on from the dispatcher of the connection, which leaves the
                            // frames sent meanwhile the time to wait together, so the small
                            // messages among them leave as one.
                            withContext(DefaultDispatcher) { }
                        }

                        done -> return
                        else -> waiting.await()
                    }
                }
            } catch (_: Exception) {
                currentCoroutineContext().ensureActive()
            }
        }

        // The first frame that waits, and when it is a small message, the small ones that follow
        // it while they fit in a batch. Under the lock.
        private fun take(taken: MutableList<ByteArray>) {
            val first = frames.removeFirstOrNull() ?: return
            var size = 1 + Frames.batched(first.size)

            taken += first

            if (!first.small()) {
                return
            }

            while (true) {
                val next = frames.firstOrNull()?.takeIf { it.small() } ?: return
                size += Frames.batched(next.size)

                if (size > maxBatch) {
                    return
                }

                taken += frames.removeFirst()
            }
        }

        private fun ByteArray.small(): Boolean =
            size <= BATCHED_MESSAGE && this[0] == Frames.MESSAGE

        /**
         * Stops writing and closes the socket. What it did not write stays kept by the
         * connection, for the next socket.
         */
        suspend fun stop() {
            writer.cancel()
            session.close()
        }

        /**
         * Writes what waits, then closes the socket.
         */
        suspend fun finish() {
            lock.withLock { finishing = true }
            wake()

            try {
                writer.join()
            } finally {
                withContext(NonCancellable) { stop() }
            }
        }
    }
}

// Wakes the one coroutine that waits for it, however many times it is raised meanwhile.
private class Signal {

    private val raised = Channel<Unit>(Channel.CONFLATED)

    fun raise() {
        val _ = raised.trySend(Unit)
    }

    suspend fun await() = raised.receive()
}

// The reasons a socket closes for a broken rule.
private val Violations = setOf(
    CloseReason.Codes.PROTOCOL_ERROR,
    CloseReason.Codes.CANNOT_ACCEPT,
    CloseReason.Codes.VIOLATED_POLICY,
    CloseReason.Codes.TOO_BIG
)
