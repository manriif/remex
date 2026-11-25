package shuttle.client.compiler.range

import shuttle.internal.instruction.AddArithmeticOperationInstruction
import shuttle.internal.instruction.ArithmeticOperationInstruction
import shuttle.internal.instruction.DecArithmeticOperationInstruction
import shuttle.internal.instruction.IncArithmeticOperationInstruction
import shuttle.internal.instruction.OperationInstruction
import shuttle.internal.instruction.ProgressionDownToOperationInstruction
import shuttle.internal.instruction.ProgressionOperationInstruction
import shuttle.internal.instruction.ProgressionUntilOperationInstruction
import shuttle.internal.instruction.SubArithmeticOperationInstruction

// How a progression computes its last value, then steps by its step or by one.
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