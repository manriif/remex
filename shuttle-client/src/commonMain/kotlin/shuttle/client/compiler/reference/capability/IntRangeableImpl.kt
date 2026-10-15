package shuttle.client.compiler.reference.capability

import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.enumerable.IntReferenceRangeImpl
import shuttle.client.compiler.enumerable.ProgressionImpl
import shuttle.client.compiler.enumerable.ProgressionKind
import shuttle.client.compiler.reference.PrimitiveType.Companion.int
import shuttle.client.dsl.enumerable.IntReferenceRange
import shuttle.client.dsl.enumerable.LongReferenceRange
import shuttle.client.dsl.enumerable.Progression
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.capability.IntRangeable

internal class IntRangeableImpl(private val operand: Operand) : IntRangeable {

    private val self: IntReference
        get() = int(operand)

    override fun RangeTo(other: ByteReference): IntReferenceRange =
        RangeTo(other.ToInt())

    override fun RangeUntil(other: ByteReference): IntReferenceRange =
        RangeUntil(other.ToInt())

    override fun DownTo(other: ByteReference): Progression<IntReference, IntReference> =
        DownTo(other.ToInt())

    override fun RangeTo(other: ShortReference): IntReferenceRange =
        RangeTo(other.ToInt())

    override fun RangeUntil(other: ShortReference): IntReferenceRange =
        RangeUntil(other.ToInt())

    override fun DownTo(other: ShortReference): Progression<IntReference, IntReference> =
        DownTo(other.ToInt())

    override fun RangeTo(other: IntReference): IntReferenceRange =
        IntReferenceRangeImpl(self, other)

    override fun RangeUntil(other: IntReference): IntReferenceRange =
        IntReferenceRangeImpl(self, other, endExclusive = true)

    override fun DownTo(other: IntReference): Progression<IntReference, IntReference> =
        ProgressionImpl(self, other, LiteralScopeImpl.Literal(1), ProgressionKind.DownTo)

    override fun RangeTo(other: LongReference): LongReferenceRange =
        self.ToLong().RangeTo(other)

    override fun RangeUntil(other: LongReference): LongReferenceRange =
        self.ToLong().RangeUntil(other)

    override fun DownTo(other: LongReference): Progression<LongReference, LongReference> =
        self.ToLong() DownTo other
}