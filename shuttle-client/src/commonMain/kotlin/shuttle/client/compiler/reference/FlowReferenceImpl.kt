package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.flow.IterationFlow
import shuttle.client.compiler.flow.TryImpl
import shuttle.client.compiler.reference.operand.ElementHandle
import shuttle.client.compiler.reference.operand.StreamIteration
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.flow.LoopControl
import shuttle.internal.instruction.CloseStreamInstruction
import shuttle.internal.instruction.NextStreamInstruction
import shuttle.internal.instruction.OpenStreamInstruction
import shuttle.internal.instruction.ToJumpInstruction
import shuttle.internal.value.ValueType
import shuttle.reference.FlowReference

internal class FlowReferenceImpl<E>(
    override val operand: Operand,
    private val createElement: (element: ElementHandle) -> E
) : FlowReference<E>,
    ReferenceInternal<FlowReference<E>> {

    override val valueType: ValueType<*>
        get() = ValueType.OfFlow

    override fun withOperand(operand: Operand): FlowReference<E> =
        FlowReferenceImpl(operand, createElement)

    // An element read from its handle, so a derived flow or a list builds its elements the same
    // way.
    fun element(element: ElementHandle): E = createElement(element)

    // A collection in memory needs no closing, so its loop goes without the try that closes a
    // flow on every way out of the loop, jumps and exceptions included. The condition comes after
    // the body, so an iteration takes a single jump.
    fun <R> loop(
        block: Block<R>,
        body: BlockScope<R>.(control: LoopControl, value: E) -> Unit,
        closes: Boolean = true
    ) {
        val collection = block.variables.createLocal("collection", ValueType.OfFlowCollection)

        val iteration = StreamIteration(
            task = block.task,
            element = block.variables.createLocal("element", ValueType.OfFlowElement)
        )

        // Each loop builds its own element, so nested loops over the same flow stay independent.
        val element = createElement(iteration)

        operand.emit(block)
        block.addInstruction(OpenStreamInstruction)
        collection.store(block)

        fun iterate(loopBlock: Block<R>) {
            val flow = IterationFlow(loopBlock)
            loopBlock.addInstruction { ToJumpInstruction(flow.conditionLabel.index) }

            flow.applyBody { loop -> body(loop, element) }

            flow.applyCondition {
                loopBlock.addInstruction {
                    NextStreamInstruction(
                        collection = collection.index,
                        element = iteration.element.index,
                        index = flow.bodyLabel.index
                    )
                }
            }
        }

        if (closes) {
            TryImpl(block) { tryBlock ->
                iterate(tryBlock)
                Result.success(Unit)
            }.finally { finallyBlock ->
                collection.emit(finallyBlock)
                finallyBlock.addInstruction(CloseStreamInstruction)
            }
        } else {
            iterate(block)
        }

        iteration.active = false
    }

    override fun toString(): String = referenceToString()
}

@Suppress("UNCHECKED_CAST")
internal val <E> FlowReference<E>.impl: FlowReferenceImpl<E>
    get() = resolved<FlowReferenceImpl<*>>() as FlowReferenceImpl<E>
