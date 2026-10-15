package shuttle.client.compiler.reference

import shuttle.client.compiler.block.LiteralScopeImpl
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.convert
import shuttle.client.compiler.operation.operation
import shuttle.client.compiler.enumerable.CharReferenceRangeImpl
import shuttle.client.compiler.enumerable.ProgressionImpl
import shuttle.client.compiler.enumerable.ProgressionKind
import shuttle.client.compiler.reference.PrimitiveType.Companion.boolean
import shuttle.client.compiler.reference.PrimitiveType.Companion.char
import shuttle.client.compiler.reference.PrimitiveType.Companion.int
import shuttle.client.dsl.enumerable.CharReferenceRange
import shuttle.client.dsl.enumerable.Progression
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.PrimitiveReferenceImpl
import shuttle.client.dsl.reference.PrimitiveReferenceInternal

internal class CharReferenceImpl(operand: Operand) :
    CharReference(),
    PrimitiveReferenceInternal<Char, CharReference> by PrimitiveReferenceImpl(char, operand) {

    override val Code: IntReference
        get() = int(convert(ToInt))

    override fun Inc(): CharReference =
        char(operation(Operation.Arithmetic.Inc))

    override fun Dec(): CharReference =
        char(operation(Operation.Arithmetic.Dec))

    override fun Plus(other: IntReference): IntReference =
        int(operation(other, Operation.Arithmetic.Add))

    override fun Minus(other: CharReference): IntReference =
        int(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: IntReference): CharReference =
        char(operation(other, Operation.Arithmetic.Sub))

    override fun LessThan(other: CharReference) =
        boolean(operation(other, Operation.Comparison.Lt))

    override fun LessThanOrEqual(other: CharReference) =
        boolean(operation(other, Operation.Comparison.Lte))

    override fun GreaterThan(other: CharReference) =
        boolean(operation(other, Operation.Comparison.Gt))

    override fun GreaterThanOrEqual(other: CharReference) =
        boolean(operation(other, Operation.Comparison.Gte))

    override fun RangeTo(other: CharReference): CharReferenceRange =
        CharReferenceRangeImpl(this, other)

    override fun RangeUntil(other: CharReference): CharReferenceRange =
        CharReferenceRangeImpl(this, other, endExclusive = true)

    override fun DownTo(other: CharReference): Progression<CharReference, IntReference> =
        ProgressionImpl(this, other, LiteralScopeImpl.Literal(1), ProgressionKind.DownTo)
}
