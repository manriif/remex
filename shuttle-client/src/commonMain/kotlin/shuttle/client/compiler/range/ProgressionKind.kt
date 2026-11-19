package shuttle.client.compiler.range

import shuttle.internal.instruction.AddArithmeticOperationInstruction
import shuttle.internal.instruction.ArithmeticOperationInstruction
import shuttle.internal.instruction.OperationInstruction
import shuttle.internal.instruction.ProgressionDownToOperationInstruction
import shuttle.internal.instruction.ProgressionOperationInstruction
import shuttle.internal.instruction.ProgressionUntilOperationInstruction
import shuttle.internal.instruction.SubArithmeticOperationInstruction

internal enum class ProgressionKind(
    val operation: OperationInstruction,
    val stepOperation: ArithmeticOperationInstruction
) {
    To(ProgressionOperationInstruction, AddArithmeticOperationInstruction),
    Until(ProgressionUntilOperationInstruction, AddArithmeticOperationInstruction),
    DownTo(ProgressionDownToOperationInstruction, SubArithmeticOperationInstruction)
}