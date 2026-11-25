package remex.client.compiler.reference

import remex.client.compiler.block.Block
import remex.client.compiler.block.Operand
import remex.client.compiler.flow.IterationFlow
import remex.client.compiler.flow.TryImpl
import remex.client.compiler.reference.operand.ElementHandle
import remex.client.compiler.reference.operand.StreamIteration
import remex.client.dsl.BlockScope
import remex.client.dsl.flow.LoopControl
import remex.internal.instruction.CloseStreamInstruction
import remex.internal.instruction.NextStreamInstruction
import remex.internal.instruction.OpenStreamInstruction
import remex.internal.instruction.ToJumpInstruction
import remex.internal.value.ValueType
import remex.reference.FlowReference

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
