package shuttle.client.stream

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import shuttle.adapter.ExportAdapter
import shuttle.client.field.decodeLeaves
import shuttle.client.program.CompiledProgram
import shuttle.client.session.ClientSession
import shuttle.codec.encode
import shuttle.codec.encodeCollection
import shuttle.session.StreamStatus
import shuttle.transport.Reader
import shuttle.transport.Writer

// Serves the flows and collectors of one invocation to the server.
// An open collection collects its flow into a channel, read one element per request.
// A failing flow fails only its collection, the server decides what it means.
internal class InvocationStreams<Input>(
    private val program: CompiledProgram<Input, *, *>,
    private val input: Input,
    private val session: ClientSession,
    private val id: Long,
    private val scope: CoroutineScope
) : AutoCloseable {

    private val collections = mutableMapOf<Long, Collection>()
    private val mutex = Mutex()

    override fun close() {
        scope.cancel()
    }

    // The collection, the stream, then the parent collection and element of a nested flow.
    suspend fun open(message: Reader) = mutex.withLock {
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
            is StreamSource.OfFlow -> FlowElements(source.flow.produceIn(scope))
            is StreamSource.OfIterator -> IteratorElements(source.iterator)
        }

        collections[collection] = Collection(stream, elements)
    }

    // Answers in its own coroutine, so a slow flow does not hold the other messages.
    suspend fun next(message: Reader) {
        val request = message.readInt()
        val collection = message.readLong()
        val open = mutex.withLock { collections[collection] }

        scope.launch {
            if (open == null) {
                session.reply(id, request) { failed("Collection $collection is not open") }
            } else {
                val result = receive(open)
                session.reply(id, request) { next(open.stream, result) }
            }
        }
    }

    suspend fun close(message: Reader) {
        val collection = message.readLong()
        mutex.withLock { collections.remove(collection) }?.elements?.cancel()
    }

    // Emits in order, before the next message is read, then replies.
    // The server waits for it, like FlowCollector.emit suspends until the element is taken.
    suspend fun emit(message: Reader) {
        val request = message.readInt()

        @Suppress("UNCHECKED_CAST")
        val target =
            program.collectors[message.readShort().toInt()] as StreamCollector<Input, Any?>

        @Suppress("UNCHECKED_CAST")
        val value = (target.adapter as ExportAdapter<Any?, Any?>).decodeLeaves(message)

        val collector: FlowCollector<Any?> = target.collector(input)
        collector.emit(value)

        session.reply(id, request) {}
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

    // The status, then the leaves of the element with their types, or the failure message.
    private fun Writer.next(stream: Stream<Any?, Any?>, pulled: Pulled) {
        when (pulled) {
            is Pulled.Element -> {
                StreamStatus.encode(Element)
                encodeCollection(stream.encoders) { it.encodeLeaf(pulled.value, this) }
            }

            is Pulled.Failed -> failed(pulled.cause.toString())
            Pulled.End -> StreamStatus.encode(End)
        }
    }

    private fun Writer.failed(message: String) {
        StreamStatus.encode(Failed)
        writeString(message)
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

    // A flow, collected ahead into a channel.
    private class FlowElements(private val channel: ReceiveChannel<Any?>) : Elements {

        override suspend fun next(): Pulled {
            val result = channel.receiveCatching()
            val failure = result.exceptionOrNull()

            return when {
                result.isSuccess -> Pulled.Element(result.getOrNull())
                failure != null -> Pulled.Failed(failure)
                else -> Pulled.End
            }
        }

        override fun cancel() = channel.cancel()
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
            id: Long
        ): InvocationStreams<Input> {
            val scope = CoroutineScope(SupervisorJob(currentCoroutineContext().job))
            return InvocationStreams(program, input, session, id, scope)
        }
    }
}
