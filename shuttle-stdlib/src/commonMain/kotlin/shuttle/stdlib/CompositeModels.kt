package shuttle.stdlib

import shuttle.annotation.FunctionTransfer

// A duration as it crosses the wire, its nanoseconds included.
@FunctionTransfer
public class DurationParts(
    public val seconds: Long,
    public val nanoseconds: Int
)

// An instant as it crosses the wire.
@FunctionTransfer
public class InstantParts(
    public val epochSeconds: Long,
    public val nanosecondsOfSecond: Int
)

// A uuid as it crosses the wire.
@FunctionTransfer
public class UuidParts(
    public val mostSignificantBits: Long,
    public val leastSignificantBits: Long
)

// A regex as it crosses the wire, its options as flags, one bit per option code.
@FunctionTransfer
public class RegexParts(
    public val pattern: String,
    public val options: Int
)
