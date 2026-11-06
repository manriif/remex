package shuttle.model

import kotlin.time.DurationUnit
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionTransfer

///////////////////////////////////////////////////////////////////////////
// Duration
///////////////////////////////////////////////////////////////////////////

// A duration as it crosses the wire, its nanoseconds included.
@FunctionTransfer
public class DurationParts(
    public val seconds: Long,
    public val nanoseconds: Int
)

@FunctionInput
public class IntDurationModel(
    public val value: Int,
    public val unit: DurationUnit
)

@FunctionInput
public class LongDurationModel(
    public val value: Long,
    public val unit: DurationUnit
)

@FunctionInput
public class DoubleDurationModel(
    public val value: Double,
    public val unit: DurationUnit
)

///////////////////////////////////////////////////////////////////////////
// Instant
///////////////////////////////////////////////////////////////////////////

// An instant as it crosses the wire.
@FunctionTransfer
public class InstantParts(
    public val epochSeconds: Long,
    public val nanosecondsOfSecond: Int
)

@FunctionInput
public class InstantEpochModel(
    public val epochSeconds: Long,
    public val nanosecondAdjustment: Int
)

///////////////////////////////////////////////////////////////////////////
// Uuid
///////////////////////////////////////////////////////////////////////////

// A uuid as it crosses the wire. Uuid.fromLongs takes it too.
@FunctionTransfer
public class UuidParts(
    public val mostSignificantBits: Long,
    public val leastSignificantBits: Long
)
