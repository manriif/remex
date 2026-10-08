package shuttle.client.compiler.primitive.number

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.conversion.Conversion
import shuttle.client.compiler.conversion.convert
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operate
import shuttle.client.compiler.primitive.char.CharReference
import shuttle.client.compiler.reference.PrimitiveReference
import shuttle.client.compiler.reference.PrimitiveReferenceImpl

private class IntReferenceImpl(source: StackValueSource) :
    IntReference(),
    NumberReferenceInternal<IntReference>,
    PrimitiveReference<Int, IntReference> by PrimitiveReferenceImpl(int, source),
    NumberReferenceBase by NumberReferenceBaseImpl(source),
    IntReferenceBase by IntReferenceBaseImpl(source) {

    override fun Inc(): IntReference =
        IntReference(operate(Operation.Arithmetic.Inc))

    override fun Dec(): IntReference =
        IntReference(operate(Operation.Arithmetic.Dec))

    override fun UnaryPlus(): IntReference = this

    override fun UnaryMinus(): IntReference =
        IntReference(operate(Operation.Arithmetic.Neg))

    override fun And(): IntReference =
        IntReference(operate(Operation.Bitwise.And))

    override fun Or(): IntReference =
        IntReference(operate(Operation.Bitwise.Or))

    override fun Xor(): IntReference =
        IntReference(operate(Operation.Bitwise.Xor))

    override fun Inv(): IntReference =
        IntReference(operate(Operation.Bitwise.Not))

    override fun Shl(bitCount: IntReference): IntReference =
        IntReference(operate(bitCount, Operation.Bitwise.Shl))

    override fun Shr(bitCount: IntReference): IntReference =
        IntReference(operate(bitCount, Operation.Bitwise.Shr))

    override fun Ushr(bitCount: IntReference): IntReference =
        IntReference(operate(bitCount, Operation.Bitwise.Ushr))

    override fun ToChar(): CharReference =
        CharReference(convert(Conversion.ToChar))
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun IntReference(source: StackValueSource): IntReference =
    IntReferenceImpl(source)