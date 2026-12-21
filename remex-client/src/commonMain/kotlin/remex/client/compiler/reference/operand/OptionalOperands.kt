package remex.client.compiler.reference.operand

import remex.client.compiler.block.Block
import remex.client.compiler.block.Operand
import remex.internal.instruction.DropStackInstruction
import remex.internal.instruction.DupStackInstruction
import remex.internal.instruction.IfNotNullJumpInstruction
import remex.internal.instruction.IfNullJumpInstruction
import remex.internal.instruction.RequireNotNullRuntimeInstruction

private class OrElseOperand(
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

/**
 * The present operand when the check is not null, the absent one otherwise.
 * A value that is its own check is read once, like Kotlin's ?: operator.
 */
internal class SelectOperand(
    private val check: Operand,
    private val present: Operand,
    private val absent: Operand
) : Operand {

    override fun emit(block: Block<*>) {
        if (present === check) {
            return OrElseOperand(check, absent).emit(block)
        }

        val absentLabel = block.label("select_absent")
        val endLabel = block.label("select_end")

        check.emit(block)
        block.addInstruction { IfNullJumpInstruction(absentLabel.index) }
        present.emit(block)
        block.jump(endLabel)

        absentLabel.place()
        absent.emit(block)
        endLabel.place()
    }
}

/**
 * The leaf, after a check that fails the program when the value is absent.
 */
internal class GuardOperand(private val check: Operand, private val leaf: Operand) : Operand {

    override fun emit(block: Block<*>) {
        if (leaf === check) {
            return RequireNotNullOperand(check).emit(block)
        }

        check.emit(block)
        block.addInstruction(RequireNotNullRuntimeInstruction)
        block.addInstruction(DropStackInstruction)
        leaf.emit(block)
    }
}
