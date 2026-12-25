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
package remex.server.interpreter

import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import remex.LimitExceededException
import remex.adapter.LeafReader
import remex.internal.instruction.Instruction
import remex.internal.instruction.LocalDecVariableInstruction
import remex.internal.instruction.LocalIncVariableInstruction
import remex.internal.instruction.LocalLoadVariableInstruction
import remex.internal.instruction.LocalPullVariableInstruction
import remex.internal.instruction.NextStreamInstruction
import remex.internal.instruction.PullLocalStreamInstruction
import remex.internal.instruction.Widening
import remex.internal.session.FlowClosure
import remex.internal.session.Leaf
import remex.server.ServerLimits
import remex.server.resource.SessionResources
import remex.server.resource.isResource
import kotlin.coroutines.cancellation.CancellationException

/**
 * What a flow handle points to. The capacity is the one the program buffered it with, if any.
 */
internal sealed interface FlowSource {

    /**
     * The same flow, run ahead of its collections like a Kotlin flow through buffer.
     */
    fun buffered(capacity: Int): FlowSource

    /**
     * A flow of the client input, or a flow field of an element of a client flow.
     */
    class Client(val stream: Short, val parent: Parent?, val capacity: Int? = null) : FlowSource {

        override fun buffered(capacity: Int): FlowSource = Client(stream, parent, capacity)
    }

    /**
     * A Produce. Each collection runs its producer in a new task, from a copy of the locals it
     * was created with. Variables stay shared, like the ones a Kotlin flow builder captures.
     * A stepped producer emits only from its own task.
     */
    class Produced(
        private val invocation: Invocation,
        val entry: Int,
        private val end: Int,
        val locals: Array<Any?>,
        val stepped: Boolean,
        val capacity: Int? = null
    ) : FlowSource {

        override fun buffered(capacity: Int): FlowSource =
            Produced(invocation, entry, end, locals, stepped, capacity)

        /**
         * What the code of the producer reads: the locals that held a value, and the inputs.
         * A flow among them leaves as its own closure. The flows and collectors of the input
         * need nothing, the client serves them again at each collection.
         */
        fun closure(resources: SessionResources): FlowClosure {
            val code = invocation.program.instructions.subList(entry, end)
            val loaded = code.mapNotNullTo(linkedSetOf()) { it.loadedLocal() }

            val pulled = code.filterIsInstance<LocalPullVariableInstruction>()
                .mapTo(linkedSetOf()) { it.index }

            val captured = loaded.mapNotNull { index ->
                when (val local = locals.getOrNull(index.toInt())) {
                    is Task.Cell ->
                        FlowClosure.Capture(index, capture(local.value, resources), local.id)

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
        private fun capture(value: RuntimeValue, resources: SessionResources): Leaf? {
            if ((value as? RuntimeValue.OfHandle)?.value is HeldObject) {
                invalid(
                    "A returned flow reads a handle the program got before it, which never " +
                            "leaves the server. Get the handle inside the flow, like " +
                            "Produce(adapter) { collector -> For(resource.Handle.Flow()) { _, " +
                            "element -> collector.Emit(element) } }."
                )
            }

            val resource = (value as? RuntimeValue.OfHandle)?.value?.takeIf { it.isResource() }
                ?: return value.leaf(resources)

            val id = resources.kept(resource) ?: invalid(
                "A returned flow reads a resource the client does not hold. " +
                        "Return the resource too, or open it inside the flow."
            )

            return Leaf.OfResource(id)
        }
    }

    /**
     * A collection or a map read as a flow, from its start at each collection. It has no
     * producer to run ahead.
     */
    class Listed(val elements: Elements) : FlowSource {

        override fun buffered(capacity: Int): FlowSource = this
    }

    /**
     * A flow of values that are not null given where one of nullable values is: each element of
     * the source is rebuilt as it comes, see [Widening].
     */
    class Widened(val source: FlowSource, val steps: List<Widening>) : FlowSource {

        override fun buffered(capacity: Int): FlowSource =
            Widened(source.buffered(capacity), steps)

        /**
         * The closure of the produced source, which widens each element it emits.
         */
        fun closure(resources: SessionResources): FlowClosure {
            val produced = source as? Produced
                ?: invalid("Only a flow that the program produces leaves the server widened")

            val closure = produced.closure(resources)

            return FlowClosure(
                entry = closure.entry,
                locals = closure.locals,
                inputs = closure.inputs,
                capacity = closure.capacity,
                widening = steps
            )
        }
    }

    /**
     * The element of a client collection that holds a nested flow, by its sequence.
     */
    class Parent(val collection: Long, val element: Int)
}

/**
 * What a collector handle points to.
 */
internal sealed interface CollectorTarget {

    /**
     * A collector of the client. One a returned flow emits to may widen each element first.
     */
    class Client(val collector: Short, val widening: List<Widening>? = null) : CollectorTarget

    class Produced(val handoff: Handoff) : CollectorTarget

    /**
     * The collector of a producer its collection runs in place.
     */
    class Stepped(val producer: Task) : CollectorTarget
}

/**
 * An open collection of a flow. Elements are read one at a time.
 */
internal sealed interface FlowCollection {

    /**
     * Reads the elements from the flow the host opened, which counts them like the client does,
     * so a nested flow names its element.
     */
    class Client(val id: Long, val elements: ClientElements) : FlowCollection {

        /**
         * The next elements of a flow that a function reads straight from what came, see
         * [ClientElements.kept], or null at the end. A failed flow fails here with its fault.
         */
        suspend fun kept(): StreamReply.Kept? = when (val reply = elements.next()) {
            is Kept -> reply
            End -> null
            is Failed -> throw ProgramException(reply.throwable)
            Exceeded -> throw LimitExceededException(ServerLimits::memory.name)
            is Next -> error("The flow keeps its elements as they came")
        }
    }

    class Produced(val handoff: Handoff, val producer: Job) : FlowCollection

    /**
     * Runs a producer that emits only from its own task in place, until its next element, like a
     * Kotlin flow emits inside the collection of its collector. Its failure is the failure of its
     * collection.
     */
    class Stepped(
        /**
         * The task of the producer, which keeps its frame and stack between its elements.
         */
        val producer: Task
    ) : FlowCollection {

        private var ended = false

        suspend fun next(consumer: Task, current: Job? = null): Element? {
            if (ended) {
                return null
            }

            try {
                val _ = producer.invocation.running(producer) {
                    producer.runFor(consumer, current) { producer.run(it) }
                }
            } catch (cause: Throwable) {
                ended = true
                throw cause
            }

            val element = producer.takeEmitted()
            ended = element == null

            return element
        }

        /**
         * The emit of the producer fails with a cancellation, so its finally blocks run, like the
         * emit of a Kotlin flow whose collection stopped. One emitting again fails again.
         */
        suspend fun close(consumer: Task) {
            val stop = CancellationException("The collection of the flow stopped")

            while (!ended) {
                ended = true

                try {
                    producer.stop(stop)

                    val _ = producer.invocation.running(producer) {
                        producer.runFor(consumer) { producer.run(it) }
                    }

                    ended = producer.takeEmitted() == null
                } catch (stopped: CancellationException) {
                    if (stopped !== stop) {
                        throw stopped
                    }
                }
            }
        }
    }

    class Listed(private val elements: Iterator<Element>) : FlowCollection {

        fun next(): Element? = if (elements.hasNext()) elements.next() else null
    }

    /**
     * The collection of a widened flow, which rebuilds each element of its source.
     */
    class Widened(val source: FlowCollection, val steps: List<Widening>) : FlowCollection
}

/**
 * The elements a flow of the client sends, read one at a time on the invocation dispatcher.
 */
internal interface ClientElements {

    val taken: Int

    /**
     * Whether the elements stay as they came, for the function that reads the flow, which makes
     * its own values from them. They then come as [StreamReply.Kept], several at a time.
     */
    val kept: Boolean

    suspend fun next(): StreamReply
}

/**
 * Hands each element of a producer to its collection. Like a Kotlin emit, the emit of the
 * producer returns only once the collection is done with the element and asks for the next one.
 * A buffered producer runs up to its capacity ahead, like a Kotlin flow through buffer.
 * The producer and its collection run on the invocation dispatcher, one at a time.
 */
internal class Handoff(capacity: Int?) {

    private val elements = Channel<Element>(capacity ?: Channel.RENDEZVOUS)
    private val resumes = if (capacity == null) Channel<Unit>(Channel.CONFLATED) else null
    private var taken = false

    suspend fun emit(element: Element) {
        elements.send(element)
        resumes?.receive()
    }

    /**
     * The next element, or null at the end. A failed producer rethrows its failure.
     */
    suspend fun next(): Element? {
        if (taken) {
            val _ = resumes?.trySend(Unit)
        }

        val received = elements.receiveCatching()
        received.exceptionOrNull()?.let { throw it }
        taken = received.isSuccess

        return received.getOrNull()
    }

    /**
     * The producer ended, with its failure if it failed.
     */
    fun close(cause: Throwable?) {
        val _ = elements.close(cause)
    }

    fun cancel() {
        elements.cancel()
        resumes?.cancel()
    }
}

/**
 * What the client answers to a request for the next element.
 */
internal sealed interface StreamReply {

    /**
     * An element, with the bytes it takes once read, as an estimate, and the resources that it
     * holds, checked when the program takes it.
     */
    class Next(
        val leaves: List<RuntimeValue>,
        val bytes: Int,
        val resources: ReceivedResources?
    ) : StreamReply

    /**
     * The next [count] elements, kept as they came, with the bytes that they take, as an
     * estimate.
     */
    class Kept(
        private val elements: ReceivedLeafReader,
        private val layout: Short,
        val count: Int,
        val bytes: Long = 0
    ) : StreamReply {

        /**
         * Begins the next element, which the function reads.
         */
        fun element(): LeafReader = elements.begin(layout)

        /**
         * The next [count] elements, as a reply of their own.
         */
        fun next(count: Int): Kept = Kept(elements, layout, count)
    }

    data object End : StreamReply

    /**
     * The elements the client sent and the program did not take yet took more than the memory
     * budget of the invocation, so the flow stopped.
     */
    data object Exceeded : StreamReply

    /**
     * The fault the client matched to the failure of its flow.
     */
    class Failed(val throwable: RuntimeThrowable) : StreamReply
}

///////////////////////////////////////////////////////////////////////////
// Locals
///////////////////////////////////////////////////////////////////////////

// The local an instruction reads, which a producer captures when it holds a value.
private fun Instruction.loadedLocal(): Short? = when (this) {
    is LocalLoadVariableInstruction -> index
    is LocalIncVariableInstruction -> index
    is LocalDecVariableInstruction -> index
    is PullLocalStreamInstruction -> local
    is NextStreamInstruction -> collection
    else -> null
}
