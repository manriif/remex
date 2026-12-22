package remex.kotlinx.datetime

import remex.annotation.Model

/**
 * A `LocalDateTime` as it crosses the wire.
 *
 * @property epochDays the days of its date from 1970-01-01
 * @property nanosecondOfDay the nanoseconds of its time from the start of the day
 */
@Model
public class LocalDateTimeParts(
    public val epochDays: Long,
    public val nanosecondOfDay: Long
)

/**
 * A `DateTimePeriod` as it crosses the wire, each component as the period gives it. A period
 * without hours, minutes, seconds and nanoseconds is a `DatePeriod`.
 *
 * @property years the whole years of the period
 * @property months the months beyond its years
 * @property days the days of the period
 * @property hours the whole hours of the period
 * @property minutes the minutes beyond its hours
 * @property seconds the seconds beyond its minutes
 * @property nanoseconds the nanoseconds beyond its seconds
 */
@Model
public class DateTimePeriodParts(
    public val years: Int,
    public val months: Int,
    public val days: Int,
    public val hours: Int,
    public val minutes: Int,
    public val seconds: Int,
    public val nanoseconds: Int
)

/**
 * A `DateTimeUnit` as it crosses the wire. One length is set, the others are zero.
 *
 * @property months the length of a month-based unit
 * @property days the length of a day-based unit
 * @property nanoseconds the length of a time-based unit
 */
@Model
public class DateTimeUnitParts(
    public val months: Int,
    public val days: Int,
    public val nanoseconds: Long
)
