package shuttle.server.interpreter

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import shuttle.server.adapter.ArgumentReader
import shuttle.server.adapter.ResultWriter

// An element of a flow, its leaves in field order.
// An element of a client flow knows where it comes from, to open its nested flows.
internal class Element(val leaves: List<RuntimeValue>, val parent: FlowSource.Parent? = null)

// What a flow handle points to.
internal sealed interface FlowSource {

    // A flow of the client input, or a flow field of an element of a client flow.
    class Client(val stream: Short, val parent: Parent?) : FlowSource

    // The channel of a Produce, fed by its producer task.
    class Produced(val channel: Channel<Element>) : FlowSource

    // The element of a client collection that holds a nested flow, by its sequence.
    class Parent(val collection: Long, val element: Int)
}

// What a collector handle points to.
internal sealed interface CollectorTarget {

    class Client(val collector: Short) : CollectorTarget

    class Produced(val channel: Channel<Element>) : CollectorTarget
}

// An open collection of a flow. Elements are read one at a time.
internal sealed interface Collection {

    // Counts the elements like the client does, so a nested flow names its element.
    class Client(val id: Long) : Collection {

        var sequence = 0
    }

    class Produced(val channel: ReceiveChannel<Element>) : Collection
}

// What the client answers to a request for the next element.
internal sealed interface StreamReply {

    class Next(val leaves: List<RuntimeValue>) : StreamReply

    data object End : StreamReply

    class Failed(val message: String) : StreamReply
}

///////////////////////////////////////////////////////////////////////////
// Function streams
///////////////////////////////////////////////////////////////////////////

// The streams a service function receives, as Kotlin flows and collectors.
// They work only during the call, since the invocation state behind them ends with it.
// The invocation state is touched on the invocation dispatcher, whatever context collects.
internal class CallStreams(private val invocation: Invocation) {

    private var active = true

    fun end() {
        active = false
    }

    // Like a program loop, the collection closes on every way out, after its end included.
    fun <T> flow(handle: RuntimeValue, element: (elements: ArgumentReader) -> T): Flow<T> {
        val source = invocation.resolve<FlowSource>(handle)

        return flow {
            val collection = onInvocation { invocation.open(source) }

            try {
                while (true) {
                    val next = onInvocation { invocation.next(collection) } ?: break
                    emit(element(StackArgumentReader(ArrayDeque(next.leaves.asReversed()))))
                }
            } finally {
                withContext(NonCancellable) { onInvocation { invocation.close(collection) } }
            }
        }
    }

    fun <T> collector(
        handle: RuntimeValue,
        element: (value: T, results: ResultWriter) -> Unit
    ): FlowCollector<T> {
        val target = invocation.resolve<CollectorTarget>(handle)

        return FlowCollector { value ->
            val leaves = ArrayDeque<RuntimeValue>()
            element(value, StackResultWriter(leaves))
            onInvocation { invocation.emit(target, leaves) }
        }
    }

    private suspend fun <T> onInvocation(block: suspend () -> T): T {
        check(active) {
            "A stream of a service function was used after the function returned"
        }

        return withContext(invocation.dispatcher) { block() }
    }
}
