package remex.client.compiler.reference

import remex.client.compiler.block.Operand
import remex.client.compiler.reference.operand.UnaryOperationOperand
import remex.client.compiler.reference.capability.IntRangeableImpl
import remex.client.compiler.reference.capability.NumericImpl
import remex.client.compiler.reference.capability.IntRangeable
import remex.client.compiler.reference.capability.Numeric
import remex.internal.instruction.IntConversionInstruction
import remex.reference.ByteReference
import remex.client.compiler.reference.capability.IntegerNarrowable
import remex.client.compiler.reference.capability.IntegerNarrowableImpl

internal class ByteReferenceImpl(operand: Operand) :
    ByteReference,
    BuiltinReferenceInternal<ByteReference> by BuiltinReferenceImpl(BuiltinType.Byte, operand),
    Numeric<ByteReference> by NumericImpl(BuiltinType.Byte, operand),
    IntegerNarrowable by IntegerNarrowableImpl(operand),
    IntRangeable by IntRangeableImpl(UnaryOperationOperand(operand, IntConversionInstruction)) {

    override fun toString(): String = referenceToString()
}

internal val ByteReference.impl: ByteReferenceImpl
    get() = resolved()
