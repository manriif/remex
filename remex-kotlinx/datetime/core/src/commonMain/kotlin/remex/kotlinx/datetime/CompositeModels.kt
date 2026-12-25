/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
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
