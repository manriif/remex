package remex.stdlib

import remex.annotation.FunctionInOut

/**
 * A duration as it crosses the wire, its nanoseconds included.
 *
 * @property seconds the whole seconds of the duration
 * @property nanoseconds the nanoseconds within its last second
 */
@FunctionInOut
public class DurationParts(
    public val seconds: Long,
    public val nanoseconds: Int
)

/**
 * An instant as it crosses the wire.
 *
 * @property epochSeconds the seconds from the epoch, 1970-01-01T00:00:00Z
 * @property nanosecondsOfSecond the nanoseconds within its second
 */
@FunctionInOut
public class InstantParts(
    public val epochSeconds: Long,
    public val nanosecondsOfSecond: Int
)

/**
 * A uuid as it crosses the wire.
 *
 * @property mostSignificantBits the 64 most significant bits
 * @property leastSignificantBits the 64 least significant bits
 */
@FunctionInOut
public class UuidParts(
    public val mostSignificantBits: Long,
    public val leastSignificantBits: Long
)

/**
 * A regex as it crosses the wire, its options as flags, one bit per option code.
 *
 * @property pattern the pattern of the regex
 * @property options its options as flags, one bit per option code
 */
@FunctionInOut
public class RegexParts(
    public val pattern: String,
    public val options: Int
)
