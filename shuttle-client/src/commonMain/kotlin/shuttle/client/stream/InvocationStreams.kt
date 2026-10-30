package shuttle.client.stream

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.ChannelResult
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
import shuttle.codec.Decoder
import shuttle.codec.Encoder
import shuttle.codec.encode
import shuttle.codec.encodeCollection
import shuttle.message.StreamStatus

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
    suspend fun open(message: Decoder.Scope) = mutex.withLock {
        val collection = message.decodeLong()
        val streamIndex = message.decodeShort().toInt()

        @Suppress("UNCHECKED_CAST")
        val (stream, flow) = if (message.decodeBoolean()) {
            val parent = checkNotNull(collections[message.decodeLong()]) {
                "Collection of a nested flow is not open"
            }

            check(parent.elementId == message.decodeInt()) {
                "Element of a nested flow is not the current one"
            }

            val element = parent.element
            val stream = parent.stream.streams[streamIndex] as Stream<Any?, Any?>

            stream to stream.flow(element)
        } else {
            val stream = program.streams[streamIndex] as Stream<Any?, Any?>
            stream to stream.flow(input)
        }

        collections[collection] = Collection(stream, flow.produceIn(scope))
    }

    // Answers in its own coroutine, so a slow flow does not hold the other messages.
    suspend fun next(message: Decoder.Scope) {
        val request = message.decodeInt()
        val collection = message.decodeLong()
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

    suspend fun close(message: Decoder.Scope) {
        val collection = message.decodeLong()
        mutex.withLock { collections.remove(collection) }?.elements?.cancel()
    }

    // Emits in order, before the next message is read, then replies.
    // The server waits for it, like FlowCollector.emit suspends until the element is taken.
    suspend fun emit(message: Decoder.Scope) {
        val request = message.decodeInt()

        @Suppress("UNCHECKED_CAST")
        val target =
            program.collectors[message.decodeShort().toInt()] as StreamCollector<Input, Any?>

        @Suppress("UNCHECKED_CAST")
        val value = (target.adapter as ExportAdapter<Any?, Any?>).decodeLeaves(message)

        val collector: FlowCollector<Any?> = target.collector(input)
        collector.emit(value)

        session.reply(id, request) {}
    }

    // Keeps the element, the server may open its nested flows next.
    private suspend fun receive(open: Collection): ChannelResult<Any?> {
        val result = open.elements.receiveCatching()

        if (result.isSuccess) {
            mutex.withLock {
                open.element = result.getOrNull()
                open.elementId++
            }
        }

        return result
    }

    // The status, then the leaves of the element with their types, or the failure message.
    private fun Encoder.Scope.next(stream: Stream<Any?, Any?>, result: ChannelResult<Any?>) {
        val failure = result.exceptionOrNull()

        when {
            result.isSuccess -> {
                val element = result.getOrNull()

                StreamStatus.encode(StreamStatus.Element)
                encodeCollection(stream.encoders) { it.encodeLeaf(element, this) }
            }

            failure != null -> failed(failure.toString())
            else -> StreamStatus.encode(StreamStatus.End)
        }
    }

    private fun Encoder.Scope.failed(message: String) {
        StreamStatus.encode(StreamStatus.Failed)
        encodeString(message)
    }

    // The server opens nested flows from its current element only, so the last one is kept.
    private class Collection(
        val stream: Stream<Any?, Any?>,
        val elements: ReceiveChannel<Any?>
    ) {

        var element: Any? = null
        var elementId = -1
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
