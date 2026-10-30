package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.UnaryOperationOperand
import shuttle.client.compiler.reference.capability.IntPromotingImpl
import shuttle.client.compiler.reference.capability.IntRangeableImpl
import shuttle.client.compiler.reference.capability.NumberOperationsImpl
import shuttle.client.dsl.reference.BuiltinReferenceInternal
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.capability.IntPromoting
import shuttle.client.dsl.reference.capability.IntRangeable
import shuttle.client.dsl.reference.capability.NumberOperations
import shuttle.instruction.IntConversionInstruction

internal class ShortReferenceImpl(operand: Operand) :
    ShortReference(),
    BuiltinReferenceInternal<ShortReference> by BuiltinReferenceImpl(BuiltinType.Short, operand),
    NumberOperations<ShortReference> by NumberOperationsImpl(BuiltinType.Short, operand),
    IntPromoting by IntPromotingImpl(operand),
    IntRangeable by IntRangeableImpl(UnaryOperationOperand(operand, IntConversionInstruction))