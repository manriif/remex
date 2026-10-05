package shuttle.client.compiler.number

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
) : RangeInternal<IntReference> by RangeInternalImpl(start, endInclusive),
    ProgressionInternal<IntReference> by ProgressionInternalImpl(start, endInclusive, step)

public class Int64Range internal constructor(
    start: StackValueSource,
    endInclusive: StackValueSource,
    step: StackValueSource = IncrementOperationSource
) : RangeInternal<LongReference> by RangeInternalImpl(start, endInclusive),
    ProgressionInternal<LongReference> by ProgressionInternalImpl(start, endInclusive, step)

public class Float32Range internal constructor(
    start: StackValueSource,
    endInclusive: StackValueSource
) : RangeInternal<FloatReference> by RangeInternalImpl(start, endInclusive)

public class Float64Range internal constructor(
    start: StackValueSource,
    endInclusive: StackValueSource
) : RangeInternal<DoubleReferenceInternal> by RangeInternalImpl(start, endInclusive)