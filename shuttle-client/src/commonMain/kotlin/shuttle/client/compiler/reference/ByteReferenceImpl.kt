package shuttle.client.compiler.reference

import shuttle.client.dsl.reference.referenceToString
import shuttle.client.dsl.reference.resolved
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.UnaryOperationOperand
import shuttle.client.compiler.reference.capability.IntPromotingImpl
import shuttle.client.compiler.reference.capability.IntRangeableImpl
import shuttle.client.compiler.reference.capability.NumericImpl
import shuttle.client.dsl.reference.BuiltinReferenceInternal
import shuttle.client.compiler.reference.capability.IntPromoting
import shuttle.client.compiler.reference.capability.IntRangeable
import shuttle.client.compiler.reference.capability.Numeric
import shuttle.instruction.IntConversionInstruction
import shuttle.reference.ByteReference

internal class ByteReferenceImpl(operand: Operand) :
    ByteReference,
    BuiltinReferenceInternal<ByteReference> by BuiltinReferenceImpl(BuiltinType.Byte, operand),
    Numeric<ByteReference> by NumericImpl(BuiltinType.Byte, operand),
    IntPromoting by IntPromotingImpl(operand),
    IntRangeable by IntRangeableImpl(UnaryOperationOperand(operand, IntConversionInstruction)) {

    override fun toString(): String = referenceToString()
}

internal val ByteReference.impl: ByteReferenceImpl
    get() = resolved()
