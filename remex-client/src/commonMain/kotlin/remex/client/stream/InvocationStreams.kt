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
package remex.client.stream

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import remex.adapter.LeafWriter
import remex.client.field.MessageLeafReader
import remex.client.field.MessageLeafWriter
import remex.client.invocable.ReturnedFlows
import remex.client.program.CompiledProgram
import remex.client.session.ClientSession
import remex.internal.codec.ValueBuffer
import remex.internal.codec.encode
import remex.internal.session.FlowClosure
import remex.internal.session.MessageKind
import remex.internal.session.ProgramLayouts
import remex.internal.session.StreamStatus
import remex.transport.ConnectionClosedException
import remex.transport.Reader
import remex.transport.Writer
import remex.utils.concurrent.DefaultDispatcher
import remex.utils.concurrent.SingleConsumerQueue
import kotlin.math.max

/**
 * Serves the flows, the collectors and the callbacks of one invocation to the server, which names
 * each by its place among those that the input [given].
 * A failing flow or collector fails only where the program uses it, with the fault that fits.
 */
internal class InvocationStreams(
    private val layouts: ProgramLayouts,
    private val given: GivenStreams,
    private val session: ClientSession,
    private val id: Long,
    private val flows: ReturnedFlows,
    private val scope: CoroutineScope
) : ExecutionStreams,
    AutoCloseable {

    private val collections = mutableMapOf<Long, Collection>()
    private val mutex = Mutex()
    private val table = layouts.table

    // The elements each collector took since the server last heard of it, the collector of a
    // collected flow first.
    private val untold = IntArray(layouts.collectors.size + 1)

    override fun close() {
        scope.cancel()
    }

    // The collection, the stream and its capacity, then the parent collection and element of a
    // nested flow.
    override suspend fun open(message: Reader) = mutex.withLock {
        val collection = message.readLong()
        val streamIndex = message.readShort().toInt()
        val capacity = message.readInt()

        val [flow, layout] = if (message.readBoolean()) {
            val parent = checkNotNull(collections[message.readLong()]) {
                "Collection of a nested flow is not open"
            }

            val element = parent.element(message.readInt())
            element.flows.getOrNull(streamIndex) to table.nested(parent.layout, streamIndex)
        } else {
            given.flows.getOrNull(streamIndex) to layouts.streams[streamIndex]
        }

        @Suppress("UNCHECKED_CAST")
        val source = checkNotNull(flow) {
            "The server collects flow $streamIndex, which the input does not give"
        } as GivenFlow<Any?>

        collections[collection] = Collection(collection, source, layout, capacity)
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
    // emit of the program returns, which fails with it, like FlowCollector.emit throws. One that
    // the server runs ahead of fails the call instead: the emit of its element returned already.
    suspend fun emit(index: Short, message: Reader) {
        @Suppress("UNCHECKED_CAST")
        val target = checkNotNull(given.collectors.getOrNull(index.toInt())) {
            "The server emitted to collector $index, which the input does not give"
        } as GivenCollector<Any?>

        val collector = target.collector
        val layout = layouts.collectors[index.toInt()]
        val capacity = target.capacity(session.flowWindow)
        val reader = MessageLeafReader(message, table, layouts = null, session, flows)
        val job = currentCoroutineContext()[Job]

        repeat(message.readInt()) {
            val value = target.element(reader.begin(layout))

            // The flow returned to the caller fails its own collection, like a Kotlin flow. It
            // gets no element once its collection is cancelled, like one of the flow builder.
            if (collector is DownstreamCollector || capacity != 0) {
                job?.ensureActive()
                collector.emit(value)
                took(index, capacity)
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

    // The callback, the call, then the leaves of its values, which the callback reads from the
    // message, its own from now on. The callback runs in its own coroutine, so the invocation
    // keeps serving the server meanwhile. Its reply holds its result, written apart then sent, or
    // the fault it failed with.
    override fun call(message: Reader) {
        val index = message.readShort().toInt()

        @Suppress("UNCHECKED_CAST")
        val target = checkNotNull(given.callbacks.getOrNull(index)) {
            "The server called callback $index, which the input does not give"
        } as GivenCallback<Function<*>>

        val layout = layouts.callbacks[index]
        val call = message.readLong()

        val values = MessageLeafReader(message, table, layouts = null, session, flows)
            .begin(layout.values)

        val _ = scope.launchSending {
            val written = ValueBuffer()
            val result = MessageLeafWriter(written, table, session)

            val failure = try {
                result.begin(table.leaves(layout.result))
                target.call(target.function, values, result)
                result.end()
                null
            } catch (cause: Throwable) {
                currentCoroutineContext().ensureActive()
                cause
            }

            session.send {
                MessageKind.encode(CallbackReply)
                writeLong(id)
                writeLong(call)
                writeBoolean(failure == null)

                if (failure == null) {
                    written.writeTo(this)
                } else {
                    session.encodeFault(this, failure)
                }
            }
        }
    }

    // The collector took an element. The server hears of it half the capacity at a time, so it
    // runs ahead while the collector works. An unlimited collector never makes it wait. It
    // suspends only to tell the server, so an element that is not told costs no suspended state.
    suspend fun took(collector: Short, capacity: Int) {
        if (capacity == Channel.UNLIMITED) {
            return
        }

        val slot = collector - FlowClosure.COLLECTOR
        val count = untold[slot] + 1

        if (count < max(1, capacity / 2)) {
            untold[slot] = count
            return
        }

        untold[slot] = 0
        return ack(collector, count)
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
        private val source: GivenFlow<Any?>,
        val layout: Short,
        capacity: Int
    ) {

        private val credits = Channel<Int>(Channel.UNLIMITED)
        private val elements = SingleConsumerQueue<Any?>()
        private val nests = table.nests(layout)

        // The flows that the elements sent hold, from the sequence of the first one on.
        private val kept = ArrayDeque<GivenStreams>()
        private var keptFrom = 0

        private val producer = scope.launch {
            val failure = try {
                source.flow.collect(Credited(capacity))
                null
            } catch (cause: Throwable) {
                currentCoroutineContext().ensureActive()
                cause
            }

            elements.close(failure)
        }

        // Takes each element of the flow once the server gave credit for it. Its emit suspends
        // only when the credit ran out, so an element that has credit costs no suspended state.
        private inner class Credited(private var credit: Int) : FlowCollector<Any?> {

            override suspend fun emit(value: Any?) {
                if (credit == 0) {
                    return emitWaiting(value)
                }

                credit--
                elements.add(value)
            }

            private suspend fun emitWaiting(value: Any?) {
                while (credit == 0) {
                    credit += credits.receive()
                }

                credit--
                elements.add(value)
            }
        }

        private val sender = scope.launchSending {
            do {
                val batch = ArrayList<Any?>()
                val ended = elements.drain(batch)
                val failure = if (ended) elements.failure else null

                if (nests) {
                    sendNesting(batch, ended, failure)
                } else {
                    send(batch.size, ended, failure) {
                        val writer = MessageLeafWriter(this, table, session)
                        batch.forEach { value -> writer.element(layout) { write(value, it) } }
                    }
                }
            } while (!ended)
        }

        // Each element is written once, which gives the flows that it holds. They are kept
        // before the elements leave, so the server finds them. So the elements are written
        // apart, then sent.
        private suspend fun sendNesting(batch: List<Any?>, ended: Boolean, failure: Throwable?) {
            val written = ValueBuffer()
            val writer = MessageLeafWriter(written, table, session)

            val nested = batch.map { value ->
                GivenStreams().also { streams ->
                    writer.streams = streams
                    writer.element(layout) { write(value, it) }
                }
            }

            mutex.withLock { kept.addAll(nested) }
            send(batch.size, ended, failure) { written.writeTo(this) }
        }

        private fun write(value: Any?, writer: LeafWriter) = source.element(value, writer)

        // Under the mutex of the streams.
        fun element(sequence: Int): GivenStreams {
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

        // The count of elements, their leaves, then whether the flow ended, with its failure.
        private suspend fun send(
            count: Int,
            ended: Boolean,
            failure: Throwable?,
            elements: Writer.() -> Unit
        ) = session.send {
                MessageKind.encode(StreamElements)
                writeLong(id)
                writeLong(collection)
                writeInt(count)
                elements()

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
        suspend fun create(
            layouts: ProgramLayouts,
            given: GivenStreams,
            session: ClientSession,
            id: Long,
            flows: ReturnedFlows
        ): InvocationStreams {
            val job = SupervisorJob(currentCoroutineContext().job)
            val scope = CoroutineScope(DefaultDispatcher + job)
            return InvocationStreams(layouts, given, session, id, flows, scope)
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

/**
 * How far the server runs ahead of each collector of the input, sent with the execution. It runs
 * ahead of none that the input does not give.
 */
internal fun Writer.encodeCollectors(
    program: CompiledProgram<*, *, *>,
    given: GivenStreams,
    window: Int
) {
    val collectors = program.binary.layouts.collectors.size

    check(given.collectors.size == collectors) {
        "The input gave ${given.collectors.size} collectors, its program has $collectors"
    }

    given.collectors.forEach { writeInt(it?.capacity(window) ?: 0) }
}
