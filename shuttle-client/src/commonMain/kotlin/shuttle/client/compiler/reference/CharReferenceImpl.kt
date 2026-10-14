package shuttle.client.compiler.reference

import shuttle.client.compiler.block.LiteralScopeImpl
import shuttle.client.dsl.range.Progression
import shuttle.client.compiler.range.ProgressionImpl
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.operation.convert
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operate
import shuttle.client.dsl.range.CharReferenceRange
import shuttle.client.compiler.range.CharReferenceRangeImpl
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.PrimitiveReferenceImpl
import shuttle.client.dsl.reference.PrimitiveReferenceInternal

internal class CharReferenceImpl(operand: Operand) :
    CharReference(),
    PrimitiveReferenceInternal<Char, CharReference> by PrimitiveReferenceImpl(char, operand) {

    override val code: IntReference by lazy { PrimitiveType.int(convert(ToInt)) }

    override fun Inc(): CharReference =
        PrimitiveType.char(operate(Operation.Arithmetic.Inc))

    override fun Dec(): CharReference =
        PrimitiveType.char(operate(Operation.Arithmetic.Dec))

    override fun Plus(other: IntReference): IntReference =
        PrimitiveType.int(operate(other, Operation.Arithmetic.Add))

    override fun Minus(other: CharReference): IntReference =
        PrimitiveType.int(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: IntReference): CharReference =
        PrimitiveType.char(operate(other, Operation.Arithmetic.Sub))

    override fun LessThan(other: CharReference) =
        PrimitiveType.boolean(operate(other, Operation.Comparison.Lt))

    override fun LessThanOrEqual(other: CharReference) =
        PrimitiveType.boolean(operate(other, Operation.Comparison.Lte))

    override fun GreaterThan(other: CharReference) =
        PrimitiveType.boolean(operate(other, Operation.Comparison.Gt))

    override fun GreaterThanOrEqual(other: CharReference) =
        PrimitiveType.boolean(operate(other, Operation.Comparison.Gte))

    override fun RangeTo(other: CharReference): CharReferenceRange =
        CharReferenceRangeImpl(this, other)

    override fun RangeUntil(other: CharReference): CharReferenceRange =
        CharReferenceRangeImpl(this, other, endExclusive = true)

    override fun DownTo(other: CharReference): Progression<CharReference, IntReference> =
        ProgressionImpl(this, other, LiteralScopeImpl.Literal(1), Operation.ProgressionDownTo)
}
