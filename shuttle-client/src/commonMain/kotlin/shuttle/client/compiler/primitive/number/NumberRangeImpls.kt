package shuttle.client.compiler.primitive.number

import shuttle.client.compiler.enumeration.ProgressionInternal
import shuttle.client.compiler.enumeration.ProgressionInternalImpl
import shuttle.client.compiler.enumeration.RangeInternal
import shuttle.client.compiler.enumeration.RangeInternalImpl
import shuttle.client.compiler.literal.LiteralScopeImpl

internal class Int32RangeImpl(
    start: IntReference,
    endInclusive: IntReference,
    step: IntReference = LiteralScopeImpl.Literal(1)
) : Int32Range(),
    RangeInternal<IntReference> by RangeInternalImpl(start, endInclusive),
    ProgressionInternal<IntReference, IntReference> by
    ProgressionInternalImpl(start, endInclusive, step)

internal class Int64RangeImpl(
    start: LongReference,
    endInclusive: LongReference,
    step: LongReference = LiteralScopeImpl.Literal(1L)
) : Int64Range(),
    RangeInternal<LongReference> by RangeInternalImpl(start, endInclusive),
    ProgressionInternal<LongReference, LongReference> by
    ProgressionInternalImpl(start, endInclusive, step)

internal class Float32RangeImpl(
    start: FloatReference,
    endInclusive: FloatReference
) : Float32Range(),
    RangeInternal<FloatReference> by RangeInternalImpl(start, endInclusive)

internal class Float64RangeImpl(
    start: DoubleReference,
    endInclusive: DoubleReference
) : Float64Range(),
    RangeInternal<DoubleReference> by RangeInternalImpl(start, endInclusive)