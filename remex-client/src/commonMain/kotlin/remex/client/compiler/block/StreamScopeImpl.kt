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
package remex.client.compiler.block

import kotlinx.coroutines.channels.Channel
import remex.adapter.Adapter
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.FlowCollectorReferenceImpl
import remex.client.compiler.reference.FlowReferenceImpl
import remex.client.compiler.reference.ProducerCollector
import remex.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import remex.client.compiler.reference.first
import remex.client.compiler.reference.firstOrNull
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.operand.ElementHandle
import remex.client.compiler.reference.pulled
import remex.client.compiler.variable.LocalVariable
import remex.client.dsl.BlockScope
import remex.internal.instruction.BufferStreamInstruction
import remex.internal.instruction.EndTaskInstruction
import remex.internal.instruction.ProduceStreamInstruction
import remex.internal.instruction.RequireRuntimeInstruction
import remex.internal.value.ValueType
import remex.reference.BooleanReference
import remex.reference.FlowCollectorReference
import remex.reference.FlowReference
import remex.reference.IntReference
import remex.reference.OptionalReference
import remex.reference.StringReference

/**
 * The flows a block scope produces, emits into and derives.
 */
internal interface StreamScopeImpl<R : Any> : ScopeContext<R>, BlockScope<R> {

    ///////////////////////////////////////////////////////////////////////////
    // Streams
    ///////////////////////////////////////////////////////////////////////////

    // A flow emitted by a task through the collector, its elements built from each iteration.
    private fun <E, T> produce(
        collector: (operand: Operand) -> FlowCollectorReferenceImpl<E>,
        element: (element: ElementHandle) -> T,
        body: BlockScope<Nothing>.(collector: FlowCollectorReference<E>) -> Unit
    ): FlowReference<T> = notClosed {
        val handle = scopeBlock.variables.createLocal("collector", ValueType.OfFlowCollector)
        val endLabel = scopeBlock.label("produce_end")
        lateinit var emitted: ProducerCollector

        scopeBlock.addInstruction {
            ProduceStreamInstruction(endLabel.index, stepped = !emitted.escapes)
        }

        val block = scopeBlock.task("produce")
        emitted = ProducerCollector(handle, block.task)
        handle.store(block)
        block.scoped { body(collector(emitted)) }
        block.addInstruction(EndTaskInstruction)
        endLabel.place()

        val flow = scopeBlock.variables.createLocal("produce", ValueType.OfFlow, temporary = true)
        flow.store(scopeBlock)

        FlowReferenceImpl(flow, element)
    }

    // A flow of the same elements, emitted by their leaves and built like the source ones.
    private fun <T> FlowReference<T>.derived(
        body: BlockScope<Nothing>.(collector: FlowCollectorReference<T>) -> Unit
    ): FlowReference<T> = produce(
        collector = FlowCollectorReferenceImpl.Companion::derived,
        element = impl::element,
        body = body
    )

    // The collector takes what the adapter exports, the elements are read like an output.
    override fun <T, M> Produce(
        adapter: Adapter<M, T>,
        body: BlockScope<Nothing>.(collector: FlowCollectorReference<T>) -> Unit
    ): FlowReference<T> = produce(
        collector = { FlowCollectorReferenceImpl.of(it, adapter) },
        element = { pulled(adapter, it) },
        body = body
    )

    override fun <E> FlowCollectorReference<E>.Emit(value: E) = notClosed {
        impl.emit(scopeBlock, value)
    }

    override fun <E> FlowCollectorReference<E>.EmitAll(flow: FlowReference<E>) {
        val collector = this

        For(flow) { _, value ->
            collector.Emit(value)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Operators
    ///////////////////////////////////////////////////////////////////////////

    // The counter is a temporary, so delegating the result names it instead of copying it.
    override fun FlowReference<*>.Count(): IntReference = notClosed {
        val variable = scopeBlock.variables.createLocal("count", ValueType.OfInt, temporary = true)
        val reference = BuiltinType.Int(variable)
        var count by LocalVariable.Property(currentBlock, listOf(variable), reference)

        Literal(0).referenceImpl.operand.emit(scopeBlock)
        variable.store(scopeBlock)

        For(this) { _, _ ->
            count += Literal(1)
        }

        reference
    }

    override fun <T> FlowReference<T>.First(): T = Take(Literal(1)).ToList().impl.first()

    override fun <T> FlowReference<T>.FirstOrNull(): OptionalReference<T> =
        Take(Literal(1)).ToList().impl.firstOrNull()

    // Like Kotlin, a capacity that is neither positive, zero nor BUFFERED throws
    // IllegalArgumentException right away.
    override fun <T> FlowReference<T>.Buffer(capacity: Int): FlowReference<T> = notClosed {
        require(capacity >= 0 || capacity == Channel.BUFFERED) {
            "Buffer size should be non-negative or BUFFERED, but was $capacity"
        }

        impl.operand.emit(scopeBlock)
        scopeBlock.addInstruction(BufferStreamInstruction(capacity))

        val flow = scopeBlock.variables.createLocal("buffer", ValueType.OfFlow, temporary = true)
        flow.store(scopeBlock)

        FlowReferenceImpl(flow, impl::element)
    }

    override fun <T, U, M> FlowReference<T>.Map(
        adapter: Adapter<M, U>,
        transform: BlockScope<Nothing>.(value: T) -> U
    ): FlowReference<U> = Produce(adapter) { collector ->
        For(this@Map) { _, value ->
            collector.Emit(transform(value))
        }
    }

    override fun <T> FlowReference<T>.Filter(
        predicate: BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T> = derived { collector ->
        For(this@Filter) { _, value ->
            If(predicate(value)) {
                collector.Emit(value)
            }
        }
    }

    // Like Kotlin, a count that is not positive throws IllegalArgumentException right away.
    override fun <T> FlowReference<T>.Take(count: IntReference): FlowReference<T> {
        val limit by count
        val message = Literal("Requested element count ") + limit + " should be positive"

        require(limit GreaterThan Literal(0), message)

        return derived { collector ->
            var taken by Literal(0)

            For(this@Take) { loop, value ->
                collector.Emit(value)
                taken += Literal(1)

                If(taken GreaterThanOrEqual limit) {
                    loop.Break()
                }
            }
        }
    }

    override fun <T> FlowReference<T>.FilterNot(
        predicate: BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T> = Filter { predicate(it).Not() }

    override fun <T> FlowReference<T>.TakeWhile(
        predicate: BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T> = derived { collector ->
        For(this@TakeWhile) { loop, value ->
            If(predicate(value).Not()) {
                loop.Break()
            }

            collector.Emit(value)
        }
    }

    // Like Kotlin, a negative count throws IllegalArgumentException right away.
    override fun <T> FlowReference<T>.Drop(count: IntReference): FlowReference<T> {
        val limit by count
        val message = Literal("Drop count should be non-negative, but had ") + limit

        require(limit GreaterThanOrEqual Literal(0), message)

        return derived { collector ->
            var dropped by Literal(0)

            For(this@Drop) { _, value ->
                If(dropped GreaterThanOrEqual limit) {
                    collector.Emit(value)
                }.Else {
                    dropped += Literal(1)
                }
            }
        }
    }

    // Like Kotlin's require, throws IllegalArgumentException with the message when false.
    private fun require(value: BooleanReference, message: StringReference) = notClosed {
        value.referenceImpl.operand.emit(scopeBlock)
        message.referenceImpl.operand.emit(scopeBlock)
        scopeBlock.addInstruction(RequireRuntimeInstruction)
    }

    override fun <T> FlowReference<T>.DropWhile(
        predicate: BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T> = derived { collector ->
        var dropping by Literal(true)

        For(this@DropWhile) { _, value ->
            If(dropping) {
                dropping = predicate(value)
            }

            If(dropping.Not()) {
                collector.Emit(value)
            }
        }
    }

    override fun <T> FlowReference<T>.OnEach(
        action: BlockScope<Nothing>.(value: T) -> Unit
    ): FlowReference<T> = derived { collector ->
        For(this@OnEach) { _, value ->
            action(value)
            collector.Emit(value)
        }
    }
}
