package shuttle.client.compiler.primitive.char

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.conversion.convert
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operate
import shuttle.client.compiler.primitive.number.IntReference
import shuttle.client.compiler.reference.PrimitiveReference
import shuttle.client.compiler.reference.PrimitiveReferenceImpl

private class CharReferenceImpl(source: StackValueSource) :
    CharReference(),
    PrimitiveReference<Char, CharReference> by PrimitiveReferenceImpl(char, source) {

    override val code: IntReference by lazy { IntReference(convert(ToInt)) }

    override fun Inc(): CharReference =
        CharReference(operate(Operation.Arithmetic.Inc))

    override fun Dec(): CharReference =
        CharReference(operate(Operation.Arithmetic.Dec))

    override fun Plus(other: IntReference): IntReference =
        IntReference(operate(other, Operation.Arithmetic.Add))

    override fun Minus(other: CharReference): IntReference =
        IntReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: IntReference): CharReference =
        CharReference(operate(other, Operation.Arithmetic.Add))

    override fun Equals(other: CharReference) =
        BooleanReference(operate(other, Operation.Comparison.Eq))

    override fun NotEquals(other: CharReference) =
        BooleanReference(operate(other, Operation.Comparison.Neq))

    override fun LessThan(other: CharReference) =
        BooleanReference(operate(other, Operation.Comparison.Lt))

    override fun LessThanOrEqual(other: CharReference) =
        BooleanReference(operate(other, Operation.Comparison.Lte))

    override fun GreaterThan(other: CharReference) =
        BooleanReference(operate(other, Operation.Comparison.Gt))

    override fun GreaterThanOrEqual(other: CharReference) =
        BooleanReference(operate(other, Operation.Comparison.Gte))

    override fun RangeTo(other: CharReference): CharacterRange =
        CharacterRangeImpl(this, other)

    override fun RangeUntil(other: CharReference): CharacterRange =
        CharacterRangeImpl(this, other.Dec())
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun CharReference(source: StackValueSource): CharReference = CharReferenceImpl(source)