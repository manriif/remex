package shuttle.server.interpreter

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import shuttle.server.adapter.FunctionResultWriter
import shuttle.session.Leaf
import shuttle.server.adapter.ResourceArgumentReader

// An element of a flow or a collection, its leaves in field order.
// An element of a client flow knows where it comes from, to open its nested flows.
// An element of a list a function returned reads its leaves when first used.
// Elements are equal when every leaf is, like models, so sets and searches compare them so.
internal class Element(read: () -> List<RuntimeValue>, val parent: FlowSource.Parent? = null) {

    constructor(leaves: List<RuntimeValue>, parent: FlowSource.Parent? = null) :
        this({ leaves }, parent)

    val leaves: List<RuntimeValue> by lazy(read)

    override fun equals(other: Any?): Boolean =
        other is Element && leaves.size == other.leaves.size &&
                leaves.zip(other.leaves).all { (leaf, otherLeaf) -> leaf.equalLeaf(otherLeaf) }

    override fun hashCode(): Int = leaves.fold(1) { hash, leaf -> 31 * hash + leaf.leafHash() }
}

// Null equals only null. Numbers of any type are equal by value, so they hash by it.
internal fun RuntimeValue.equalLeaf(other: RuntimeValue): Boolean =
    if (this == RuntimeValue.Null || other == RuntimeValue.Null) this == other else equalTo(other)

private fun RuntimeValue.leafHash(): Int = when (this) {
    RuntimeValue.Null -> 0
    is RuntimeValue.Numeric -> value.toDouble().hashCode()
    else -> value.hashCode()
}

// What a flow handle points to.
internal sealed interface FlowSource {

    // A flow of the client input, or a flow field of an element of a client flow.
    class Client(val stream: Short, val parent: Parent?) : FlowSource

    // The channel of a Produce, fed by its producer task.
    class Produced(val channel: Channel<Element>) : FlowSource

    // A collection or a map read as a flow, from its start at each collection.
    class Listed(val elements: Elements) : FlowSource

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

    class Listed(val elements: Iterator<Element>) : Collection
}

// What the client answers to a request for the next element.
internal sealed interface StreamReply {

    class Next(val leaves: List<Leaf?>) : StreamReply

    data object End : StreamReply

    // The fault the client matched to the failure of its flow.
    class Failed(val throwable: RuntimeThrowable) : StreamReply
}

///////////////////////////////////////////////////////////////////////////
// Function streams
///////////////////////////////////////////////////////////////////////////

// The streams a service function receives, as Kotlin flows and collectors.
// They work only during the call, since the invocation state behind them ends with it.
// The invocation state is touched on the invocation dispatcher, whatever context collects.
// A failing stream throws the Kotlin throwable of its program throwable into the function.
// A function rethrowing it fails with that program throwable, not with a new match.
internal class CallStreams(private val invocation: Invocation) {

    private var active = true
    private val failures = mutableListOf<RuntimeThrowable>()

    fun end() {
        active = false
    }

    // The program throwable a stream failed with, when the function rethrows its throwable.
    // Across a coroutine boundary of the function, coroutines may recover the throwable as a copy
    // of the same class and message, caused by the original. The copy stands for it too.
    fun failure(throwable: Throwable): RuntimeThrowable? = failures.firstOrNull { failure ->
        val original = failure.throwable

        throwable === original ||
                throwable.cause === original &&
                throwable::class == original::class &&
                throwable.message == original.message
    }

    // Like a program loop, the collection closes on every way out, after its end included.
    fun <T> flow(
        handle: RuntimeValue,
        element: (elements: ResourceArgumentReader) -> T
    ): Flow<T> {
        val source = invocation.source(handle)

        return flow {
            val collection = onInvocation { invocation.open(source) }

            try {
                while (true) {
                    val next = onInvocation { invocation.next(collection) } ?: break
                    val leaves = ArrayDeque(next.leaves.asReversed())
                    emit(element(StackResourceArgumentReader(leaves)))
                }
            } finally {
                withContext(NonCancellable) { onInvocation { invocation.close(collection) } }
            }
        }
    }

    fun <T> collector(
        handle: RuntimeValue,
        element: (value: T, results: FunctionResultWriter) -> Unit
    ): FlowCollector<T> {
        val target = invocation.resolve<CollectorTarget>(handle)

        // The invocation owns a resource an element holds, like one a function returns.
        return FlowCollector { value ->
            val leaves = ArrayDeque<RuntimeValue>()
            element(value, StackFunctionResultWriter(leaves, invocation))
            onInvocation { invocation.emit(target, leaves) }
        }
    }

    private suspend fun <T> onInvocation(block: suspend () -> T): T {
        check(active) {
            "A stream of a service function was used after the function returned"
        }

        // The throwable is rebuilt and kept on the invocation dispatcher, then thrown here.
        // Thrown out of withContext, coroutines could recover it as a copy, which is not the
        // throwable kept.
        val failure = try {
            return withContext(invocation.dispatcher) {
                try {
                    block()
                } catch (cause: ProgramException) {
                    failures += cause.throwable
                    val _ = cause.throwable.throwable
                    throw cause
                }
            }
        } catch (cause: ProgramException) {
            cause
        }

        throw failure.throwable.throwable
    }
}
