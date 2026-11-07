package shuttle.model

import kotlin.time.Duration
import kotlin.time.DurationUnit
import kotlin.time.Instant
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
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

@FunctionInput
public class DurationPairModel(
    public val value: Duration,
    public val other: Duration
)

@FunctionInput
public class DurationIntModel(
    public val value: Duration,
    public val other: Int
)

@FunctionInput
public class DurationDoubleModel(
    public val value: Duration,
    public val other: Double
)

@FunctionInput
public class DurationBoundsModel(
    public val value: Duration,
    public val minimumValue: Duration,
    public val maximumValue: Duration
)

@FunctionInput
public class DurationUnitModel(
    public val value: Duration,
    public val unit: DurationUnit
)

@FunctionOutput
public class NullableDurationModel(public val value: Duration?)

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

@FunctionInput
public class InstantDurationModel(
    public val value: Instant,
    public val other: Duration
)

@FunctionInput
public class InstantPairModel(
    public val value: Instant,
    public val other: Instant
)

@FunctionOutput
public class NullableInstantModel(public val value: Instant?)

///////////////////////////////////////////////////////////////////////////
// Uuid
///////////////////////////////////////////////////////////////////////////

// A uuid as it crosses the wire. Uuid.fromLongs takes it too.
@FunctionTransfer
public class UuidParts(
    public val mostSignificantBits: Long,
    public val leastSignificantBits: Long
)
