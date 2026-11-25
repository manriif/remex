package remex.client.compiler.reference.capability

import remex.client.compiler.block.Operand
import remex.client.compiler.literal.LiteralScopeImpl
import remex.client.compiler.range.IntReferenceRangeImpl
import remex.client.compiler.range.ProgressionImpl
import remex.client.compiler.range.ProgressionKind
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.impl
import remex.client.dsl.range.IntReferenceRange
import remex.client.dsl.range.LongReferenceRange
import remex.client.dsl.range.Progression
import remex.reference.ByteReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.ShortReference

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