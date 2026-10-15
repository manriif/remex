package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.variable.LocalVariable
import shuttle.instruction.DropStackInstruction
import shuttle.instruction.DupStackInstruction
import shuttle.instruction.IfNotNullJumpInstruction
import shuttle.instruction.IfNullJumpInstruction
import shuttle.instruction.PullStreamInstruction
import shuttle.instruction.RequireNotNullRuntimeInstruction
import shuttle.value.ValueType

///////////////////////////////////////////////////////////////////////////
// Optional
///////////////////////////////////////////////////////////////////////////

internal class OrElseOperand(
    private val value: Operand,
    private val fallback: Operand
) : Operand {

    override fun emit(block: Block<*>) {
        val endLabel = block.label("or_else_end")

        value.emit(block)
        block.addInstruction(DupStackInstruction)
        block.addInstruction { IfNotNullJumpInstruction(endLabel.index) }
        block.addInstruction(DropStackInstruction)
        fallback.emit(block)
        endLabel.place()
    }
}

internal class RequireNotNullOperand(private val value: Operand) : Operand {

    override fun emit(block: Block<*>) {
        value.emit(block)
        block.addInstruction(RequireNotNullRuntimeInstruction)
    }
}

internal class SlotOperand : Operand {

    var target: Operand? = null

    override fun emit(block: Block<*>) {
        checkNotNull(target) { "A Map value was used outside its Map lambda" }.emit(block)
    }
}

internal class MapOperand(
    private val value: Operand,
    private val valueType: ValueType<*>,
    private val slot: SlotOperand,
    private val result: Operand
) : Operand {

    override fun emit(block: Block<*>) {
        val endLabel = block.label("map_end")

        value.emit(block)
        block.addInstruction(DupStackInstruction)
        block.addInstruction { IfNullJumpInstruction(endLabel.index) }

        val local = block.variables.createLocal("map", valueType)
        local.store(block)

        slot.target = local
        result.emit(block)
        slot.target = null

        endLabel.place()
    }
}

///////////////////////////////////////////////////////////////////////////
// Flow
///////////////////////////////////////////////////////////////////////////

internal class StreamIteration(
    val collection: LocalVariable<Int>,
    val element: LocalVariable<Int>
) {

    var active = true
}

internal class StreamPullOperand(
    private val iteration: StreamIteration,
    private val field: LocalVariable<*>
) : Operand {

    override fun emit(block: Block<*>) {
        check(iteration.active) {
            "A flow element was used outside its loop"
        }

        iteration.collection.emit(block)
        iteration.element.emit(block)
        block.addInstruction(PullStreamInstruction(field.index))
    }
}