package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.operation.Conversion
import shuttle.client.compiler.operation.ConversionOperand
import shuttle.client.compiler.reference.PrimitiveType.Companion.byte
import shuttle.client.compiler.reference.capability.IntPromotingImpl
import shuttle.client.compiler.reference.capability.IntRangeableImpl
import shuttle.client.compiler.reference.capability.NumberOperationsImpl
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.PrimitiveReferenceImpl
import shuttle.client.dsl.reference.PrimitiveReferenceInternal
import shuttle.client.dsl.reference.capability.IntPromoting
import shuttle.client.dsl.reference.capability.IntRangeable
import shuttle.client.dsl.reference.capability.NumberOperations

internal class ByteReferenceImpl(operand: Operand) :
    ByteReference(),
    PrimitiveReferenceInternal<Byte, ByteReference> by PrimitiveReferenceImpl(byte, operand),
    NumberOperations<ByteReference> by NumberOperationsImpl(byte, operand),
    IntPromoting by IntPromotingImpl(operand),
    IntRangeable by IntRangeableImpl(ConversionOperand(operand, Conversion.ToInt))