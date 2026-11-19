package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.UnaryOperationOperand
import shuttle.client.compiler.reference.capability.IntRangeableImpl
import shuttle.client.compiler.reference.capability.NumericImpl
import shuttle.client.compiler.reference.capability.IntRangeable
import shuttle.client.compiler.reference.capability.Numeric
import shuttle.internal.instruction.IntConversionInstruction
import shuttle.reference.ByteReference
import shuttle.client.compiler.reference.capability.IntegerNarrowable
import shuttle.client.compiler.reference.capability.IntegerNarrowableImpl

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
