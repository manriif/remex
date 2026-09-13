package shuttle.client.compiler.numbers

import shuttle.client.compiler.block.StackValue
import shuttle.client.compiler.enumerables.ProgressionInternal
import shuttle.client.compiler.enumerables.ProgressionInternalImpl

public class Int32Range internal constructor(
    start: StackValue,
    endInclusive: StackValue,
    step: StackValue
) : NumericRange<Int32> by NumericRangeImpl(start, endInclusive),
    ProgressionInternal<Int32> by ProgressionInternalImpl(start, endInclusive, step)

public class Int64Range internal constructor(
    start: StackValue,
    endInclusive: StackValue,
    step: StackValue
) : NumericRange<Int64> by NumericRangeImpl(start, endInclusive),
    ProgressionInternal<Int64> by ProgressionInternalImpl(start, endInclusive, step)

public class Float32Range internal constructor(
    start: StackValue,
    endInclusive: StackValue
) : NumericRange<Float32> by NumericRangeImpl(start, endInclusive)

public class Float64Range internal constructor(
    start: StackValue,
    endInclusive: StackValue
) : NumericRange<Float64> by NumericRangeImpl(start, endInclusive)