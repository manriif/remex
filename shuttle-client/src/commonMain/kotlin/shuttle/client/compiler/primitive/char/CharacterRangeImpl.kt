package shuttle.client.compiler.primitive.char

import shuttle.client.compiler.enumeration.ProgressionInternal
import shuttle.client.compiler.enumeration.ProgressionInternalImpl
import shuttle.client.compiler.enumeration.RangeInternal
import shuttle.client.compiler.enumeration.RangeInternalImpl
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.primitive.number.IntReference

internal class CharacterRangeImpl(
    start: CharReference,
    endInclusive: CharReference,
    step: IntReference = LiteralScopeImpl.Literal(1)
) : CharacterRange(),
    RangeInternal<CharReference> by RangeInternalImpl(start, endInclusive),
    ProgressionInternal<CharReference, IntReference> by
    ProgressionInternalImpl(start, endInclusive, step)