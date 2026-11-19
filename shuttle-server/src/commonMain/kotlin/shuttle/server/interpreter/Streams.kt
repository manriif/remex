package shuttle.server.interpreter

import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.currentCoroutineContext
import kotlin.coroutines.ContinuationInterceptor
import shuttle.internal.instruction.LocalLoadVariableInstruction
import shuttle.internal.instruction.LocalPullVariableInstruction
import shuttle.internal.session.FlowClosure
import shuttle.internal.session.Leaf
import shuttle.server.adapter.FunctionResultWriter
import shuttle.server.adapter.FunctionArgumentReader
import shuttle.server.resource.SessionResources

// An element of a flow or a collection, its leaves in field order.
// An element of a client flow knows where it comes from, to open its nested flows.
// An element of a list a function returned reads its leaves when first used.
// Elements are equal when every leaf is, like models, so sets and searches compare them so.
internal class Element private constructor(
    private val read: Lazy<List<RuntimeValue>>,
    val parent: FlowSource.Parent?
) {

    constructor(read: () -> List<RuntimeValue>, parent: FlowSource.Parent? = null) :
        this(lazy(read), parent)

    // Known leaves need no lazy reading.
    constructor(leaves: List<RuntimeValue>, parent: FlowSource.Parent? = null) :
        this(lazyOf(leaves), parent)

    val leaves: List<RuntimeValue>
        get() = read.value

    override fun equals(other: Any?): Boolean =
        other is Element && leaves.size == other.leaves.size &&
                leaves.zip(other.leaves).all { (leaf, otherLeaf) -> leaf.equalLeaf(otherLeaf) }

    override fun hashCode(): Int = leaves.fold(1) { hash, leaf -> 31 * hash + leaf.leafHash() }
}

// A value of a sealed hierarchy: its case and the fields of that case. Equal when both are, like
// two data classes of the same class.
internal class SealedValue(val case: Short, val fields: Element) {

    override fun equals(other: Any?): Boolean =
        other is SealedValue && case == other.case && fields == other.fields

    override fun hashCode(): Int = 31 * case + fields.hashCode()
}

// Null equals only null. Numbers of any type are equal by value, so they hash by it.
internal fun RuntimeValue.equalLeaf(other: RuntimeValue): Boolean =
    if (this == RuntimeValue.Null || other == RuntimeValue.Null) this == other else equalTo(other)

private fun RuntimeValue.leafHash(): Int = when (this) {
    RuntimeValue.Null -> 0
    is RuntimeValue.Numeric -> value.toDouble().hashCode()
    else -> value.hashCode()
}

// What a flow handle points to. The capacity is the one the program buffered it with, if any.
internal sealed interface FlowSource {

    // The same flow, run ahead of its collections like a Kotlin flow through buffer.
    fun buffered(capacity: Int): FlowSource

    // A flow of the client input, or a flow field of an element of a client flow.
    class Client(val stream: Short, val parent: Parent?, val capacity: Int? = null) : FlowSource {

        override fun buffered(capacity: Int): FlowSource = Client(stream, parent, capacity)
    }

    // A Produce. Each collection runs its producer in a new task, from a copy of the locals it
    // was created with. Variables stay shared, like the ones a Kotlin flow builder captures.
    class Produced(
        private val invocation: Invocation,
        val entry: Int,
        private val end: Int,
        val locals: Array<Any?>,
        val capacity: Int? = null
    ) : FlowSource {

        override fun buffered(capacity: Int): FlowSource =
            Produced(invocation, entry, end, locals, capacity)

        // What the code of the producer reads: the locals that held a value, and the inputs.
        // A flow among them leaves as its own closure. The flows and collectors of the input
        // need nothing, the client serves them again at each collection.
        suspend fun closure(resources: SessionResources): FlowClosure {
            val code = invocation.program.instructions.subList(entry, end)

            val loaded = code.filterIsInstance<LocalLoadVariableInstruction>()
                .mapTo(linkedSetOf()) { it.index }

            val pulled = code.filterIsInstance<LocalPullVariableInstruction>()
                .mapTo(linkedSetOf()) { it.index }

            val captured = loaded.mapNotNull { index ->
                when (val local = locals.getOrNull(index.toInt())) {
                    is Task.Cell -> {
                        FlowClosure.Capture(index, capture(local.value, resources), local.id)
                    }

                    is RuntimeValue -> FlowClosure.Capture(index, capture(local, resources))
                    else -> null
                }
            }

            val inputs = pulled.map { index ->
                FlowClosure.Capture(index, capture(invocation.host.import(index), resources))
            }

            return FlowClosure(entry, captured, inputs, capacity)
        }

        // A resource the flow reads must be one the client holds, so the client can release it.
        // A handle never leaves the server, so the flow must get it again at each collection.
        private suspend fun capture(value: RuntimeValue, resources: SessionResources): Leaf? {
            if ((value as? RuntimeValue.OfHandle)?.value is HeldObject) {
                invalid(
                    "A returned flow reads a handle the program got before it, which never " +
                            "leaves the server. Get the handle inside the flow, like " +
                            "Produce(adapter) { collector -> For(resource.Handle.Flow()) { _, " +
                            "element -> collector.Emit(element) } }."
                )
            }

            val resource = (value as? RuntimeValue.OfHandle)?.value as? AutoCloseable
                ?: return value.leaf(resources)

            val id = resources.kept(resource) ?: invalid(
                "A returned flow reads a resource the client does not hold. " +
                        "Return the resource too, or open it inside the flow."
            )

            return Leaf.OfResource(id)
        }
    }

    // A collection or a map read as a flow, from its start at each collection. It has no
    // producer to run ahead.
    class Listed(val elements: Elements) : FlowSource {

        override fun buffered(capacity: Int): FlowSource = this
    }

    // The element of a client collection that holds a nested flow, by its sequence.
    class Parent(val collection: Long, val element: Int)
}

// What a collector handle points to.
internal sealed interface CollectorTarget {

    class Client(val collector: Short) : CollectorTarget

    class Produced(val handoff: Handoff) : CollectorTarget
}

// An open collection of a flow. Elements are read one at a time.
internal sealed interface Collection {

    // Counts the elements like the client does, so a nested flow names its element. It reads them
    // from the flow the host opened.
    class Client(val id: Long, val elements: ClientElements) : Collection {

        var sequence = 0
    }

    class Produced(val handoff: Handoff, val producer: Job) : Collection

    class Listed(val elements: Iterator<Element>) : Collection
}

// The elements a flow of the client sends, read one at a time on the invocation dispatcher.
internal interface ClientElements {

    suspend fun next(): StreamReply
}

// Hands each element of a producer to its collection. Like a Kotlin emit, the emit of the
// producer returns only once the collection is done with the element and asks for the next one.
// A buffered producer runs up to its capacity ahead, like a Kotlin flow through buffer.
// The producer and its collection run on the invocation dispatcher, one at a time.
internal class Handoff(capacity: Int?) {

    private val elements = Channel<Element>(capacity ?: Channel.RENDEZVOUS)
    private val resumes = if (capacity == null) Channel<Unit>(Channel.CONFLATED) else null
    private var taken = false

    suspend fun emit(element: Element) {
        elements.send(element)
        resumes?.receive()
    }

    // The next element, or null at the end. A failed producer rethrows its failure.
    suspend fun next(): Element? {
        if (taken) {
            val _ = resumes?.trySend(Unit)
        }

        val received = elements.receiveCatching()
        received.exceptionOrNull()?.let { throw it }
        taken = received.isSuccess

        return received.getOrNull()
    }

    // The producer ended, with its failure if it failed.
    fun close(cause: Throwable?) {
        val _ = elements.close(cause)
    }

    fun cancel() {
        elements.cancel()
        resumes?.cancel()
    }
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
// A flow it opens is called from the call of the task, like a Kotlin flow from its collection.
internal class CallStreams(private val invocation: Invocation, private val task: Task) {

    private var active = true
    private val failures = mutableListOf<RuntimeThrowable>()

    fun end() {
        active = false
    }

    // The program throwable a stream failed with, when the function rethrows its throwable.
    fun failure(throwable: Throwable): RuntimeThrowable? = failures.standingFor(throwable)

    fun <T> flow(handle: RuntimeValue, element: (elements: FunctionArgumentReader) -> T): Flow<T> =
        flow(invocation.source(handle), element)

    // Like a program loop, the collection closes on every way out, after its end included.
    fun <T> flow(source: FlowSource, element: (elements: FunctionArgumentReader) -> T): Flow<T> =
        flow {
            val collection = onInvocation { invocation.open(source, task) }

            try {
                while (true) {
                    val next = onInvocation { invocation.next(collection) } ?: break
                    emit(element(ElementArgumentReader(next.leaves, next.parent, this@CallStreams)))
                }
            } finally {
                withContext(NonCancellable) { onInvocation { invocation.close(collection) } }
            }
        }

    fun <T> collector(
        handle: RuntimeValue,
        element: (value: T, results: FunctionResultWriter) -> Unit
    ): FlowCollector<T> {
        val target = resolve<CollectorTarget>(handle)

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
        // throwable kept. A function already on the invocation dispatcher runs the block in place.
        val dispatcher = currentCoroutineContext()[ContinuationInterceptor]

        val failure = try {
            return if (dispatcher === invocation.dispatcher) {
                kept(block)
            } else {
                withContext(invocation.dispatcher) { kept(block) }
            }
        } catch (cause: ProgramException) {
            cause
        }

        throw failure.throwable.throwable
    }

    private suspend fun <T> kept(block: suspend () -> T): T = try {
        block()
    } catch (cause: ProgramException) {
        failures += cause.throwable
        val _ = cause.throwable.throwable
        throw cause
    }
}
