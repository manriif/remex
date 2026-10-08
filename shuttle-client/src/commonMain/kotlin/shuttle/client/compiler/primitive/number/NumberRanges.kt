package shuttle.client.compiler.primitive.number

import shuttle.client.compiler.enumeration.ProgressionInternal
import shuttle.client.compiler.enumeration.RangeInternal

public sealed class Int32Range :
    RangeInternal<IntReference>,
    ProgressionInternal<IntReference, IntReference>

public sealed class Int64Range :
    RangeInternal<LongReference>,
    ProgressionInternal<LongReference, LongReference>

public sealed class Float32Range : RangeInternal<FloatReference>

public sealed class Float64Range : RangeInternal<DoubleReference>