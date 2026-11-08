package shuttle.client.compiler.reference.capability

import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.enumerable.IntReferenceRangeImpl
import shuttle.client.compiler.enumerable.ProgressionImpl
import shuttle.client.compiler.enumerable.ProgressionKind
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.impl
import shuttle.client.dsl.enumerable.IntReferenceRange
import shuttle.client.dsl.enumerable.LongReferenceRange
import shuttle.client.dsl.enumerable.Progression
import shuttle.client.compiler.reference.capability.IntRangeable
import shuttle.reference.ByteReference
import shuttle.reference.ShortReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference

internal class IntRangeableImpl(private val operand: Operand) : IntRangeable {

    private val self: IntReference
        get() = BuiltinType.Int(operand)

    override fun RangeTo(other: ByteReference): IntReferenceRange =
        RangeTo(other.impl.ToInt())

    override fun RangeUntil(other: ByteReference): IntReferenceRange =
        RangeUntil(other.impl.ToInt())

    override fun DownTo(other: ByteReference): Progression<IntReference, IntReference> =
        DownTo(other.impl.ToInt())

    override fun RangeTo(other: ShortReference): IntReferenceRange =
        RangeTo(other.impl.ToInt())

    override fun RangeUntil(other: ShortReference): IntReferenceRange =
        RangeUntil(other.impl.ToInt())

    override fun DownTo(other: ShortReference): Progression<IntReference, IntReference> =
        DownTo(other.impl.ToInt())

    override fun RangeTo(other: IntReference): IntReferenceRange =
        IntReferenceRangeImpl(self, other)

    override fun RangeUntil(other: IntReference): IntReferenceRange =
        IntReferenceRangeImpl(self, other, endExclusive = true)

    override fun DownTo(other: IntReference): Progression<IntReference, IntReference> =
        ProgressionImpl(self, other, LiteralScopeImpl.Literal(1), ProgressionKind.DownTo)

    override fun RangeTo(other: LongReference): LongReferenceRange =
        self.impl.ToLong().impl.RangeTo(other)

    override fun RangeUntil(other: LongReference): LongReferenceRange =
        self.impl.ToLong().impl.RangeUntil(other)

    override fun DownTo(other: LongReference): Progression<LongReference, LongReference> =
        self.impl.ToLong().impl.DownTo(other)
}