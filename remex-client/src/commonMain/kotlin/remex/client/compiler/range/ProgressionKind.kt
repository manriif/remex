package remex.client.compiler.range

import remex.internal.instruction.AddArithmeticOperationInstruction
import remex.internal.instruction.ArithmeticOperationInstruction
import remex.internal.instruction.DecArithmeticOperationInstruction
import remex.internal.instruction.IncArithmeticOperationInstruction
import remex.internal.instruction.OperationInstruction
import remex.internal.instruction.ProgressionDownToOperationInstruction
import remex.internal.instruction.ProgressionOperationInstruction
import remex.internal.instruction.ProgressionUntilOperationInstruction
import remex.internal.instruction.SubArithmeticOperationInstruction

/**
 * How a progression computes its last value, then steps by its step or by one.
 */
internal enum class ProgressionKind(
    val operation: OperationInstruction,
    val stepOperation: ArithmeticOperationInstruction,
    val unitStepOperation: ArithmeticOperationInstruction
) {
    To(
        ProgressionOperationInstruction,
        AddArithmeticOperationInstruction,
        IncArithmeticOperationInstruction
    ),

    Until(
        ProgressionUntilOperationInstruction,
        AddArithmeticOperationInstruction,
        IncArithmeticOperationInstruction
    ),

    DownTo(
        ProgressionDownToOperationInstruction,
        SubArithmeticOperationInstruction,
        DecArithmeticOperationInstruction
    )
}