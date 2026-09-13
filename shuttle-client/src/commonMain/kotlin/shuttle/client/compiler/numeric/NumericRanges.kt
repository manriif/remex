package shuttle.client.compiler.numeric

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.enumeration.ProgressionInternal
import shuttle.client.compiler.enumeration.ProgressionInternalImpl
import shuttle.client.compiler.enumeration.RangeInternal
import shuttle.client.compiler.enumeration.RangeInternalImpl
import shuttle.client.compiler.operation.IncrementOperationSource

public class Int32Range internal constructor(
    start: StackValueSource,
    endInclusive: StackValueSource,
    step: StackValueSource = IncrementOperationSource
) : RangeInternal<Int32Internal> by RangeInternalImpl(start, endInclusive),
    ProgressionInternal<Int32> by ProgressionInternalImpl(start, endInclusive, step)

public class Int64Range internal constructor(
    start: StackValueSource,
    endInclusive: StackValueSource,
    step: StackValueSource = IncrementOperationSource
) : RangeInternal<Int64Internal> by RangeInternalImpl(start, endInclusive),
    ProgressionInternal<Int64> by ProgressionInternalImpl(start, endInclusive, step)

public class Float32Range internal constructor(
    start: StackValueSource,
    endInclusive: StackValueSource
) : RangeInternal<Float32Internal> by RangeInternalImpl(start, endInclusive)

public class Float64Range internal constructor(
    start: StackValueSource,
    endInclusive: StackValueSource
) : RangeInternal<Float64Internal> by RangeInternalImpl(start, endInclusive)