package shuttle.client.compiler.character

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.enumeration.ProgressionInternal
import shuttle.client.compiler.enumeration.ProgressionInternalImpl
import shuttle.client.compiler.enumeration.RangeInternal
import shuttle.client.compiler.enumeration.RangeInternalImpl
import shuttle.client.compiler.operation.IncrementOperationSource

public class CharacterRange internal constructor(
    start: StackValueSource,
    endInclusive: StackValueSource,
    step: StackValueSource = IncrementOperationSource
) : RangeInternal<CharacterInternal> by RangeInternalImpl(start, endInclusive),
    ProgressionInternal<Character> by ProgressionInternalImpl(start, endInclusive, step)