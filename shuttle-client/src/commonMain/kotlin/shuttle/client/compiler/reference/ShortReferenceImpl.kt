package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.operation.Conversion
import shuttle.client.compiler.operation.ConversionOperand
import shuttle.client.compiler.reference.PrimitiveType.Companion.short
import shuttle.client.compiler.reference.capability.IntPromotingImpl
import shuttle.client.compiler.reference.capability.IntRangeableImpl
import shuttle.client.compiler.reference.capability.NumberOperationsImpl
import shuttle.client.dsl.reference.PrimitiveReferenceImpl
import shuttle.client.dsl.reference.PrimitiveReferenceInternal
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.capability.IntPromoting
import shuttle.client.dsl.reference.capability.IntRangeable
import shuttle.client.dsl.reference.capability.NumberOperations

internal class ShortReferenceImpl(operand: Operand) :
    ShortReference(),
    PrimitiveReferenceInternal<Short, ShortReference> by PrimitiveReferenceImpl(short, operand),
    NumberOperations<ShortReference> by NumberOperationsImpl(short, operand),
    IntPromoting by IntPromotingImpl(operand),
    IntRangeable by IntRangeableImpl(ConversionOperand(operand, Conversion.ToInt))