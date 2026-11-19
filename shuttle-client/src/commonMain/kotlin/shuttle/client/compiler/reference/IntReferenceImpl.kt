package shuttle.client.compiler.reference

import shuttle.client.compiler.reference.capability.BitwiseOperable
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.compiler.reference.capability.IntRangeableImpl
import shuttle.client.compiler.reference.capability.NumericImpl
import shuttle.client.compiler.reference.capability.IntRangeable
import shuttle.client.compiler.reference.capability.Numeric
import shuttle.internal.instruction.CharConversionInstruction
import shuttle.reference.IntReference
import shuttle.reference.CharReference
import shuttle.client.compiler.reference.capability.BitwiseOperableImpl
import shuttle.client.compiler.reference.capability.IntegerNarrowable
import shuttle.client.compiler.reference.capability.IntegerNarrowableImpl

internal class IntReferenceImpl(operand: Operand) :
    IntReference,
    BuiltinReferenceInternal<IntReference> by BuiltinReferenceImpl(BuiltinType.Int, operand),
    Numeric<IntReference> by NumericImpl(BuiltinType.Int, operand),
    BitwiseOperable<IntReference> by BitwiseOperableImpl(BuiltinType.Int, operand),
    IntegerNarrowable by IntegerNarrowableImpl(operand),
    IntRangeable by IntRangeableImpl(operand) {

    fun ToChar(): CharReference =
        BuiltinType.Char(operation(CharConversionInstruction))

    override fun toString(): String = referenceToString()
}

internal val IntReference.impl: IntReferenceImpl
    get() = resolved()
