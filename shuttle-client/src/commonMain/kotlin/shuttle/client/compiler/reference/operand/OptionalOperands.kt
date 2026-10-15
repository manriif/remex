package shuttle.client.compiler.reference.operand

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.instruction.DropStackInstruction
import shuttle.instruction.DupStackInstruction
import shuttle.instruction.IfNotNullJumpInstruction
import shuttle.instruction.IfNullJumpInstruction
import shuttle.instruction.RequireNotNullRuntimeInstruction
import shuttle.value.ValueType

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
