package shuttle.client.stream

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import shuttle.adapter.ExportAdapter
import shuttle.client.field.decode
import shuttle.client.invocable.ReturnedFlows
import shuttle.client.program.CompiledProgram
import shuttle.client.session.ClientSession
import shuttle.internal.codec.encode
import shuttle.internal.codec.encodeCollection
import shuttle.internal.session.MessageKind
import shuttle.internal.session.StreamStatus
import shuttle.transport.ConnectionClosedException
import shuttle.transport.Reader
import shuttle.transport.Writer
import kotlin.math.max

// Serves the flows and collectors of one invocation to the server.
// A failing flow or collector fails only where the program uses it, with the fault that fits.
internal class InvocationStreams<Input>(
    private val program: CompiledProgram<Input, *, *>,
    private val input: Input,
    private val session: ClientSession,
    private val id: Long,
    private val flows: ReturnedFlows,
    private val scope: CoroutineScope
) : ExecutionStreams,
    AutoCloseable {

    private val collections = mutableMapOf<Long, Collection>()
    private val mutex = Mutex()
    private val layouts = program.binary.layouts

    // The elements each collector took since the server last heard of it.
    private val untold = mutableMapOf<Short, Int>()

    override fun close() {
        scope.cancel()
    }

    // The collection, the stream and its capacity, then the parent collection and element of a
    // nested flow.
    override suspend fun open(message: Reader) = mutex.withLock {
        val collection = message.readLong()
        val streamIndex = message.readShort().toInt()
        val capacity = message.readInt()

        @Suppress("UNCHECKED_CAST")
        val (stream, source, layout) = if (message.readBoolean()) {
            val parent = checkNotNull(collections[message.readLong()]) {
                "Collection of a nested flow is not open"
            }

            val stream = parent.stream.streams[streamIndex] as Stream<Any?, Any?>
            val layout = layouts.table.nested(parent.layout, streamIndex)

            Triple(stream, stream.source(parent.element(message.readInt())), layout)
        } else {
            val stream = program.streams[streamIndex] as Stream<Any?, Any?>
            Triple(stream, stream.source(input), layouts.streams[streamIndex])
        }

        // A collection reads like a flow of its elements.
        val flow = when (source) {
            is StreamSource.OfFlow -> source.flow
            is StreamSource.OfIterator -> source.iterator.asFlow()
        }

        collections[collection] = Collection(collection, stream, layout, flow, capacity)
    }

    // The credit the server gives, then the element it reads, before which none is kept.
    override suspend fun request(message: Reader) {
        val collection = message.readLong()
        val count = message.readInt()
        val current = message.readInt()

        mutex.withLock { collections[collection]?.request(count, current) }
    }

    override suspend fun close(message: Reader) {
        val collection = message.readLong()
        mutex.withLock { collections.remove(collection) }?.cancel()
    }

    // Emits in order, before the next message is read.
    override suspend fun emit(message: Reader) = emit(message.readShort(), message)

    // The collector, then its elements. A collector of the caller takes each element before the
    // emit of the program returns, which fails with it, like FlowCollector.emit throws.
    suspend fun emit(index: Short, message: Reader) {
        @Suppress("UNCHECKED_CAST")
        val target = program.collectors[index.toInt()] as StreamCollector<Input, Any?>

        @Suppress("UNCHECKED_CAST")
        val adapter = target.adapter as ExportAdapter<Any?, Any?>
        val collector: FlowCollector<Any?> = checkNotNull(target.collector(input)) {
            "The server emitted to collector $index, which the input does not give"
        }

        val layout = layouts.collectors[index.toInt()]

        repeat(message.readInt()) {
            val leaves = layouts.table.decodeElement(message, layout)
            val value = adapter.decode(leaves.iterator(), session, flows)

            // The flow returned to the caller fails its own collection, like a Kotlin flow.
            if (collector is DownstreamCollector) {
                collector.emit(value)
                took(index, target.capacity(input, session.flowWindow))
            } else {
                val failure = try {
                    collector.emit(value)
                    null
                } catch (cause: Throwable) {
                    currentCoroutineContext().ensureActive()
                    cause
                }

                ack(index, 1, failure)
            }
        }
    }

    // The callback, the call, then the leaves of its values. The callback runs in its own
    // coroutine, so the invocation keeps serving the server meanwhile. Its reply holds its result,
    // or the fault it failed with.
    override suspend fun call(message: Reader) {
        val index = message.readShort().toInt()

        @Suppress("UNCHECKED_CAST")
        val target = program.callbacks[index] as InputCallback<Input, Function<*>>

        val layout = layouts.callbacks[index]
        val call = message.readLong()
        val leaves = layouts.table.decodeElement(message, layout.values).iterator()

        val values = target.adapter.values.map { adapter ->
            @Suppress("UNCHECKED_CAST")
            (adapter as ExportAdapter<Any?, Any?>).decode(leaves, session, flows)
        }

        val _ = scope.launchSending {
            var failure: Throwable? = null

            val result = try {
                target.adapter.call(target.callback(input), values)
            } catch (cause: Throwable) {
                currentCoroutineContext().ensureActive()
                failure = cause
                null
            }

            session.send {
                MessageKind.encode(CallbackReply)
                writeLong(id)
                writeLong(call)
                writeBoolean(failure == null)

                if (failure == null) {
                    val results = target.results.map { it.leaf(result, session) }
                    layouts.table.encodeElement(this, results, layout.result)
                } else {
                    session.encodeFault(this, failure)
                }
            }
        }
    }

    // The collector took an element. The server hears of it half the capacity at a time, so it
    // runs ahead while the collector works. An unlimited collector never makes it wait.
    suspend fun took(collector: Short, capacity: Int) {
        if (capacity == Channel.UNLIMITED) {
            return
        }

        val count = (untold[collector] ?: 0) + 1

        if (count < max(1, capacity / 2)) {
            untold[collector] = count
            return
        }

        untold -= collector
        ack(collector, count)
    }

    // How many elements the collector took, then whether the last one failed, with its fault.
    private suspend fun ack(collector: Short, count: Int, failure: Throwable? = null) =
        session.send {
            MessageKind.encode(CollectorAck)
            writeLong(id)
            writeShort(collector)
            writeInt(count)
            writeBoolean(failure != null)
            failure?.let { session.encodeFault(this, it) }
        }

    ///////////////////////////////////////////////////////////////////////////
    // Collections
    ///////////////////////////////////////////////////////////////////////////

    // Collects its flow in its own coroutine, up to the credit the server gave, and sends what it
    // collected meanwhile in one message. The server opens the nested flows of its current
    // element only, so the elements before it are no longer kept.
    private inner class Collection(
        private val collection: Long,
        val stream: Stream<Any?, Any?>,
        val layout: Short,
        flow: Flow<Any?>,
        capacity: Int
    ) {

        private val credits = Channel<Int>(Channel.UNLIMITED)
        private val elements = Channel<Any?>(Channel.UNLIMITED)

        // The elements sent from the sequence of the first one on, when they have nested flows.
        private val kept = ArrayDeque<Any?>()
        private var keptFrom = 0

        private val producer = scope.launch {
            var credit = capacity

            val failure = try {
                flow.collect { value ->
                    while (credit == 0) {
                        credit += credits.receive()
                    }

                    credit--
                    elements.send(value)
                }

                null
            } catch (cause: Throwable) {
                currentCoroutineContext().ensureActive()
                cause
            }

            val _ = elements.close(failure)
        }

        private val sender = scope.launchSending {
            do {
                val batch = mutableListOf<Any?>()
                var next = elements.receiveCatching()

                while (next.isSuccess) {
                    batch += next.getOrNull()
                    next = elements.tryReceive()
                }

                if (stream.streams.isNotEmpty()) {
                    mutex.withLock { kept.addAll(batch) }
                }

                send(batch, next.isClosed, next.exceptionOrNull())
            } while (!next.isClosed)
        }

        // Under the mutex of the streams.
        fun element(sequence: Int): Any? {
            check(sequence - keptFrom in kept.indices) {
                "Element of a nested flow is no longer kept"
            }

            return kept[sequence - keptFrom]
        }

        // Under the mutex of the streams.
        fun request(count: Int, current: Int) {
            val _ = credits.trySend(count)

            while (keptFrom < current && kept.isNotEmpty()) {
                kept.removeFirst()
                keptFrom++
            }
        }

        fun cancel() {
            producer.cancel()
            sender.cancel()
        }

        // The elements with their leaves, then whether the flow ended, with its failure.
        private suspend fun send(batch: List<Any?>, ended: Boolean, failure: Throwable?) =
            session.send {
                MessageKind.encode(StreamElements)
                writeLong(id)
                writeLong(collection)

                encodeCollection(batch) { value ->
                    val leaves = stream.encoders.map { it.leaf(value, session) }
                    layouts.table.encodeElement(this, leaves, layout)
                }

                val status = when {
                    !ended -> StreamStatus.Open
                    failure == null -> StreamStatus.End
                    else -> StreamStatus.Failed
                }

                StreamStatus.encode(status)
                failure?.let { session.encodeFault(this, it) }
            }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        // A failing flow must not fail the invocation, so collections are supervised.
        suspend fun <Input> create(
            program: CompiledProgram<Input, *, *>,
            input: Input,
            session: ClientSession,
            id: Long,
            flows: ReturnedFlows
        ): InvocationStreams<Input> {
            val scope = CoroutineScope(SupervisorJob(currentCoroutineContext().job))
            return InvocationStreams(program, input, session, id, flows, scope)
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Sending
///////////////////////////////////////////////////////////////////////////

// A coroutine of the streams sending on its own, which a closed connection ends. The invocation
// tells its caller, so nothing is lost. Its cancellation may come too late to stop a send already
// past its last suspension point.
private fun CoroutineScope.launchSending(block: suspend CoroutineScope.() -> Unit) = launch {
    try {
        block()
    } catch (_: ConnectionClosedException) {
        // The invocation ends with the connection.
    }
}

///////////////////////////////////////////////////////////////////////////
// Collectors
///////////////////////////////////////////////////////////////////////////

// How far the server runs ahead of each collector of the input, sent with the execution.
internal fun <Input> Writer.encodeCollectors(
    program: CompiledProgram<Input, *, *>,
    input: Input,
    window: Int
) = encodeCollection(program.collectors) { writeInt(it.capacity(input, window)) }
