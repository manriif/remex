package shuttle.client.compiler.operation

import shuttle.client.compiler.block.HasInstruction
import shuttle.instruction.AddArithmeticOperationInstruction
import shuttle.instruction.AndBitwiseOperationInstruction
import shuttle.instruction.AndLogicalOperationInstruction
import shuttle.instruction.ContainsComparisonOperationInstruction
import shuttle.instruction.ContainsStringOperationInstruction
import shuttle.instruction.ContainsUntilComparisonOperationInstruction
import shuttle.instruction.DecArithmeticOperationInstruction
import shuttle.instruction.DivArithmeticOperationInstruction
import shuttle.instruction.EndsWithStringOperationInstruction
import shuttle.instruction.EqComparisonOperationInstruction
import shuttle.instruction.GetOperationInstruction
import shuttle.instruction.GtComparisonOperationInstruction
import shuttle.instruction.GteComparisonOperationInstruction
import shuttle.instruction.IncArithmeticOperationInstruction
import shuttle.instruction.IsNotNullComparisonOperationInstruction
import shuttle.instruction.IsNullComparisonOperationInstruction
import shuttle.instruction.LtComparisonOperationInstruction
import shuttle.instruction.LteComparisonOperationInstruction
import shuttle.instruction.MulArithmeticOperationInstruction
import shuttle.instruction.NegArithmeticOperationInstruction
import shuttle.instruction.NeqComparisonOperationInstruction
import shuttle.instruction.NotBitwiseOperationInstruction
import shuttle.instruction.NotLogicalOperationInstruction
import shuttle.instruction.OperationInstruction
import shuttle.instruction.OrBitwiseOperationInstruction
import shuttle.instruction.OrLogicalOperationInstruction
import shuttle.instruction.ProgressionDownToOperationInstruction
import shuttle.instruction.ProgressionOperationInstruction
import shuttle.instruction.ProgressionUntilOperationInstruction
import shuttle.instruction.RemArithmeticOperationInstruction
import shuttle.instruction.ShlShiftBitwiseOperationInstruction
import shuttle.instruction.ShrShiftBitwiseOperationInstruction
import shuttle.instruction.SizeOperationInstruction
import shuttle.instruction.StartsWithStringOperationInstruction
import shuttle.instruction.SubArithmeticOperationInstruction
import shuttle.instruction.UshrShiftBitwiseOperationInstruction
import shuttle.instruction.XorBitwiseOperationInstruction

internal sealed class Operation(override val instruction: OperationInstruction) : HasInstruction {

    sealed class Unary(instruction: OperationInstruction) : Operation(instruction)

    sealed class Binary(instruction: OperationInstruction) : Operation(instruction)

    object Arithmetic {

        data object Neg : Unary(NegArithmeticOperationInstruction)
        data object Inc : Unary(IncArithmeticOperationInstruction)
        data object Dec : Unary(DecArithmeticOperationInstruction)
        data object Add : Binary(AddArithmeticOperationInstruction)
        data object Sub : Binary(SubArithmeticOperationInstruction)
        data object Mul : Binary(MulArithmeticOperationInstruction)
        data object Div : Binary(DivArithmeticOperationInstruction)
        data object Rem : Binary(RemArithmeticOperationInstruction)
    }

    object Comparison {

        data object Eq : Binary(EqComparisonOperationInstruction)
        data object Neq : Binary(NeqComparisonOperationInstruction)
        data object Lt : Binary(LtComparisonOperationInstruction)
        data object Lte : Binary(LteComparisonOperationInstruction)
        data object Gt : Binary(GtComparisonOperationInstruction)
        data object Gte : Binary(GteComparisonOperationInstruction)
        data object Contains : Operation(ContainsComparisonOperationInstruction)
        data object ContainsUntil : Operation(ContainsUntilComparisonOperationInstruction)
        data object IsNull : Unary(IsNullComparisonOperationInstruction)
        data object IsNotNull : Unary(IsNotNullComparisonOperationInstruction)
    }

    object Bitwise {

        data object And : Binary(AndBitwiseOperationInstruction)
        data object Or : Binary(OrBitwiseOperationInstruction)
        data object Xor : Binary(XorBitwiseOperationInstruction)
        data object Not : Unary(NotBitwiseOperationInstruction)
        data object Shl : Binary(ShlShiftBitwiseOperationInstruction)
        data object Shr : Binary(ShrShiftBitwiseOperationInstruction)
        data object Ushr : Binary(UshrShiftBitwiseOperationInstruction)
    }

    object Logical {

        data object And : Binary(AndLogicalOperationInstruction)
        data object Or : Binary(OrLogicalOperationInstruction)
        data object Not : Unary(NotLogicalOperationInstruction)
    }

    data object Progression : Operation(ProgressionOperationInstruction)
    data object ProgressionUntil : Operation(ProgressionUntilOperationInstruction)
    data object ProgressionDownTo : Operation(ProgressionDownToOperationInstruction)

    data object Size : Unary(SizeOperationInstruction)
    data object Get : Binary(GetOperationInstruction)

    object Text {

        class Contains(ignoreCase: Boolean) :
            Binary(ContainsStringOperationInstruction(ignoreCase))

        class StartsWith(ignoreCase: Boolean) :
            Binary(StartsWithStringOperationInstruction(ignoreCase))

        class EndsWith(ignoreCase: Boolean) : Binary(EndsWithStringOperationInstruction(ignoreCase))
    }
}