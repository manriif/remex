package shuttle.client.stream

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import shuttle.adapter.ExportAdapter
import shuttle.client.field.decodeElement
import shuttle.client.invocable.ReturnedFlows
import shuttle.client.program.CompiledProgram
import shuttle.client.session.ClientSession
import shuttle.codec.encode
import shuttle.codec.encodeCollection
import shuttle.session.StreamStatus
import shuttle.transport.Reader
import shuttle.transport.Writer

// Serves the flows and collectors of one invocation to the server.
// An open collection collects its flow into a channel, read one element per request.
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

    override fun close() {
        scope.cancel()
    }

    // The collection, the stream, then the parent collection and element of a nested flow.
    override suspend fun open(message: Reader) = mutex.withLock {
        val collection = message.readLong()
        val streamIndex = message.readShort().toInt()

        @Suppress("UNCHECKED_CAST")
        val (stream, source) = if (message.readBoolean()) {
            val parent = checkNotNull(collections[message.readLong()]) {
                "Collection of a nested flow is not open"
            }

            check(parent.elementId == message.readInt()) {
                "Element of a nested flow is not the current one"
            }

            val element = parent.element
            val stream = parent.stream.streams[streamIndex] as Stream<Any?, Any?>

            stream to stream.source(element)
        } else {
            val stream = program.streams[streamIndex] as Stream<Any?, Any?>
            stream to stream.source(input)
        }

        val elements = when (source) {
            is StreamSource.OfFlow -> FlowElements(source.flow, scope)
            is StreamSource.OfIterator -> IteratorElements(source.iterator)
        }

        collections[collection] = Collection(stream, elements)
    }

    // Answers in its own coroutine, so a slow flow does not hold the other messages.
    override suspend fun next(message: Reader) {
        val request = message.readInt()
        val collection = message.readLong()
        val open = mutex.withLock { collections[collection] }

        scope.launch {
            if (open == null) {
                val failure = IllegalStateException("Collection $collection is not open")
                session.reply(id, request) { failed(failure) }
            } else {
                val result = receive(open)
                session.reply(id, request) { next(open.stream, result) }
            }
        }
    }

    override suspend fun close(message: Reader) {
        val collection = message.readLong()
        mutex.withLock { collections.remove(collection) }?.elements?.cancel()
    }

    // Emits in order, before the next message is read, then replies.
    // The server waits for it, like FlowCollector.emit suspends until the element is taken.
    // A failing collector fails the emit of the program, like FlowCollector.emit throws.
    override suspend fun emit(message: Reader) {
        val request = message.readInt()
        emit(request, message.readShort(), message)
    }

    // The request and the collector, then the element.
    suspend fun emit(request: Int, index: Short, message: Reader) {
        @Suppress("UNCHECKED_CAST")
        val target = program.collectors[index.toInt()] as StreamCollector<Input, Any?>

        @Suppress("UNCHECKED_CAST")
        val adapter = target.adapter as ExportAdapter<Any?, Any?>
        val value = adapter.decodeElement(message, session, flows)

        val collector: FlowCollector<Any?> = target.collector(input)

        // The flow returned to the caller fails its own collection, like a Kotlin flow.
        if (collector is DownstreamCollector) {
            collector.emit(value)
            session.reply(id, request) { writeBoolean(false) }
            return
        }

        val failure = try {
            collector.emit(value)
            null
        } catch (cause: Throwable) {
            currentCoroutineContext().ensureActive()
            cause
        }

        session.reply(id, request) {
            writeBoolean(failure != null)
            failure?.let { session.encodeFault(this, it) }
        }
    }

    // Keeps the element, the server may open its nested flows next.
    private suspend fun receive(open: Collection): Pulled {
        val pulled = open.elements.next()

        if (pulled is Pulled.Element) {
            mutex.withLock {
                open.element = pulled.value
                open.elementId++
            }
        }

        return pulled
    }

    // The status, then the leaves of the element with their types, or the fault of the failure.
    private fun Writer.next(stream: Stream<Any?, Any?>, pulled: Pulled) {
        when (pulled) {
            is Pulled.Element -> {
                StreamStatus.encode(Element)
                encodeCollection(stream.encoders) { it.encodeLeaf(pulled.value, this, session) }
            }

            is Pulled.Failed -> failed(pulled.cause)
            Pulled.End -> StreamStatus.encode(End)
        }
    }

    private fun Writer.failed(cause: Throwable) {
        StreamStatus.encode(Failed)
        session.encodeFault(this, cause)
    }

    // The server opens nested flows from its current element only, so the last one is kept.
    private class Collection(
        val stream: Stream<Any?, Any?>,
        val elements: Elements
    ) {

        var element: Any? = null
        var elementId = -1
    }

    ///////////////////////////////////////////////////////////////////////////
    // Elements
    ///////////////////////////////////////////////////////////////////////////

    // An element, the end, or the failure of the stream.
    private sealed interface Pulled {

        class Element(val value: Any?) : Pulled

        data object End : Pulled

        class Failed(val cause: Throwable) : Pulled
    }

    // The elements of an open collection, pulled one per request.
    private sealed interface Elements {

        suspend fun next(): Pulled

        fun cancel()
    }

    // A flow, collected one element per request. Like a Kotlin emit, its emit returns only once
    // the server asks for the next element.
    private class FlowElements(flow: Flow<Any?>, scope: CoroutineScope) : Elements {

        private val elements = Channel<Any?>()
        private val resumes = Channel<Unit>(Channel.CONFLATED)
        private var taken = false

        private val collection = scope.launch {
            val failure = try {
                flow.collect { value ->
                    elements.send(value)
                    resumes.receive()
                }

                null
            } catch (cause: Throwable) {
                currentCoroutineContext().ensureActive()
                cause
            }

            val _ = elements.close(failure)
        }

        override suspend fun next(): Pulled {
            if (taken) {
                val _ = resumes.trySend(Unit)
            }

            val result = elements.receiveCatching()
            val failure = result.exceptionOrNull()
            taken = result.isSuccess

            return when {
                result.isSuccess -> Pulled.Element(result.getOrNull())
                failure != null -> Pulled.Failed(failure)
                else -> Pulled.End
            }
        }

        override fun cancel() {
            collection.cancel()
            elements.cancel()
            resumes.cancel()
        }
    }

    // A collection, read in place.
    private class IteratorElements(private val iterator: Iterator<Any?>) : Elements {

        override suspend fun next(): Pulled = try {
            if (iterator.hasNext()) Pulled.Element(iterator.next()) else Pulled.End
        } catch (cause: Exception) {
            Pulled.Failed(cause)
        }

        override fun cancel() = Unit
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
