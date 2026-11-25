package remex.client.compiler.reference

import remex.client.compiler.reference.capability.BitwiseOperable
import remex.client.compiler.block.Operand
import remex.client.compiler.reference.operand.operation
import remex.client.compiler.reference.capability.IntRangeableImpl
import remex.client.compiler.reference.capability.NumericImpl
import remex.client.compiler.reference.capability.IntRangeable
import remex.client.compiler.reference.capability.Numeric
import remex.internal.instruction.CharConversionInstruction
import remex.reference.IntReference
import remex.reference.CharReference
import remex.client.compiler.reference.capability.BitwiseOperableImpl
import remex.client.compiler.reference.capability.IntegerNarrowable
import remex.client.compiler.reference.capability.IntegerNarrowableImpl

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
