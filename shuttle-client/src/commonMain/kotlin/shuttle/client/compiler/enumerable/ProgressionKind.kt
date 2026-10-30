package shuttle.client.compiler.enumerable

import shuttle.instruction.AddArithmeticOperationInstruction
import shuttle.instruction.ArithmeticOperationInstruction
import shuttle.instruction.OperationInstruction
import shuttle.instruction.ProgressionDownToOperationInstruction
import shuttle.instruction.ProgressionOperationInstruction
import shuttle.instruction.ProgressionUntilOperationInstruction
import shuttle.instruction.SubArithmeticOperationInstruction

internal enum class ProgressionKind(
    val operation: OperationInstruction,
    val stepOperation: ArithmeticOperationInstruction
) {
    To(ProgressionOperationInstruction, AddArithmeticOperationInstruction),
    Until(ProgressionUntilOperationInstruction, AddArithmeticOperationInstruction),
    DownTo(ProgressionDownToOperationInstruction, SubArithmeticOperationInstruction)
}