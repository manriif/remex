package shuttle.client.compiler.reference

import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.convert
import shuttle.client.compiler.operation.operation
import shuttle.client.compiler.enumerable.CharReferenceRangeImpl
import shuttle.client.compiler.enumerable.ProgressionImpl
import shuttle.client.compiler.enumerable.ProgressionKind
import shuttle.client.dsl.enumerable.CharReferenceRange
import shuttle.client.dsl.enumerable.Progression
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.BuiltinReferenceInternal

internal class CharReferenceImpl(operand: Operand) :
    CharReference(),
    BuiltinReferenceInternal<CharReference> by BuiltinReferenceImpl(BuiltinType.Char, operand) {

    override val Code: IntReference
        get() = BuiltinType.Int(convert(ToInt))

    override fun Inc(): CharReference =
        BuiltinType.Char(operation(Operation.Arithmetic.Inc))

    override fun Dec(): CharReference =
        BuiltinType.Char(operation(Operation.Arithmetic.Dec))

    override fun Plus(other: IntReference): CharReference =
        BuiltinType.Char(operation(other, Operation.Arithmetic.Add))

    override fun Minus(other: CharReference): IntReference =
        BuiltinType.Int(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: IntReference): CharReference =
        BuiltinType.Char(operation(other, Operation.Arithmetic.Sub))

    override fun LessThan(other: CharReference) =
        BuiltinType.Boolean(operation(other, Operation.Comparison.Lt))

    override fun LessThanOrEqual(other: CharReference) =
        BuiltinType.Boolean(operation(other, Operation.Comparison.Lte))

    override fun GreaterThan(other: CharReference) =
        BuiltinType.Boolean(operation(other, Operation.Comparison.Gt))

    override fun GreaterThanOrEqual(other: CharReference) =
        BuiltinType.Boolean(operation(other, Operation.Comparison.Gte))

    override fun RangeTo(other: CharReference): CharReferenceRange =
        CharReferenceRangeImpl(this, other)

    override fun RangeUntil(other: CharReference): CharReferenceRange =
        CharReferenceRangeImpl(this, other, endExclusive = true)

    override fun DownTo(other: CharReference): Progression<CharReference, IntReference> =
        ProgressionImpl(this, other, LiteralScopeImpl.Literal(1), ProgressionKind.DownTo)
}
