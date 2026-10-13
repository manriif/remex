package shuttle.client.compiler.instruction

import shuttle.client.compiler.block.BlockLabelResolver
import shuttle.client.compiler.operation.Operation
import shuttle.instruction.AddArithmeticOperationInstruction
import shuttle.instruction.AndBitwiseOperationInstruction
import shuttle.instruction.ContainsComparisonOperationInstruction
import shuttle.instruction.ContainsUntilComparisonOperationInstruction
import shuttle.instruction.DivArithmeticOperationInstruction
import shuttle.instruction.EqComparisonOperationInstruction
import shuttle.instruction.DecArithmeticOperationInstruction
import shuttle.instruction.GtComparisonOperationInstruction
import shuttle.instruction.GteComparisonOperationInstruction
import shuttle.instruction.IncArithmeticOperationInstruction
import shuttle.instruction.IsNotNullComparisonOperationInstruction
import shuttle.instruction.IsNullComparisonOperationInstruction
import shuttle.instruction.AndLogicalOperationInstruction
import shuttle.instruction.NotLogicalOperationInstruction
import shuttle.instruction.OrLogicalOperationInstruction
import shuttle.instruction.LtComparisonOperationInstruction
import shuttle.instruction.LteComparisonOperationInstruction
import shuttle.instruction.MulArithmeticOperationInstruction
import shuttle.instruction.NegArithmeticOperationInstruction
import shuttle.instruction.NeqComparisonOperationInstruction
import shuttle.instruction.NotBitwiseOperationInstruction
import shuttle.instruction.OrBitwiseOperationInstruction
import shuttle.instruction.ProgressionOperationInstruction
import shuttle.instruction.ProgressionUntilOperationInstruction
import shuttle.instruction.RemArithmeticOperationInstruction
import shuttle.instruction.ShlShiftBitwiseOperationInstruction
import shuttle.instruction.ShrShiftBitwiseOperationInstruction
import shuttle.instruction.SubArithmeticOperationInstruction
import shuttle.instruction.UshrShiftBitwiseOperationInstruction
import shuttle.instruction.XorBitwiseOperationInstruction
import kotlin.jvm.JvmInline

@JvmInline
internal value class OperationPendingInstruction(private val operation: Operation) :
    PendingInstruction {

    override fun BlockLabelResolver.resolve() = when (operation) {
        Operation.Arithmetic.Add -> AddArithmeticOperationInstruction
        Operation.Arithmetic.Sub -> SubArithmeticOperationInstruction
        Operation.Arithmetic.Mul -> MulArithmeticOperationInstruction
        Operation.Arithmetic.Div -> DivArithmeticOperationInstruction
        Operation.Arithmetic.Rem -> RemArithmeticOperationInstruction
        Operation.Arithmetic.Neg -> NegArithmeticOperationInstruction
        Operation.Arithmetic.Inc -> IncArithmeticOperationInstruction
        Operation.Arithmetic.Dec -> DecArithmeticOperationInstruction
        Operation.Comparison.Eq -> EqComparisonOperationInstruction
        Operation.Comparison.Neq -> NeqComparisonOperationInstruction
        Operation.Comparison.Lt -> LtComparisonOperationInstruction
        Operation.Comparison.Lte -> LteComparisonOperationInstruction
        Operation.Comparison.Gt -> GtComparisonOperationInstruction
        Operation.Comparison.Gte -> GteComparisonOperationInstruction
        Operation.Comparison.Contains -> ContainsComparisonOperationInstruction
        Operation.Comparison.ContainsUntil -> ContainsUntilComparisonOperationInstruction
        Operation.Comparison.IsNull -> IsNullComparisonOperationInstruction
        Operation.Comparison.IsNotNull -> IsNotNullComparisonOperationInstruction
        Operation.Logical.And -> AndLogicalOperationInstruction
        Operation.Logical.Or -> OrLogicalOperationInstruction
        Operation.Logical.Not -> NotLogicalOperationInstruction
        Operation.Bitwise.And -> AndBitwiseOperationInstruction
        Operation.Bitwise.Not -> NotBitwiseOperationInstruction
        Operation.Bitwise.Xor -> XorBitwiseOperationInstruction
        Operation.Bitwise.Or -> OrBitwiseOperationInstruction
        Operation.Bitwise.Shl -> ShlShiftBitwiseOperationInstruction
        Operation.Bitwise.Shr -> ShrShiftBitwiseOperationInstruction
        Operation.Bitwise.Ushr -> UshrShiftBitwiseOperationInstruction
        Operation.Progression -> ProgressionOperationInstruction
        Operation.ProgressionUntil -> ProgressionUntilOperationInstruction
    }
}