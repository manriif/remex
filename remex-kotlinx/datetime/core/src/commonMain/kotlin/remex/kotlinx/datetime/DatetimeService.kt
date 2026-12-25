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
// The service mirrors members of the types of kotlinx-datetime as extensions that programs call.
@file:Suppress("EXTENSION_SHADOWED_BY_MEMBER")

package remex.kotlinx.datetime

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DateTimePeriod
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.FixedOffsetTimeZone
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalIsoWeekDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.YearMonth
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import remex.annotation.Composite
import remex.annotation.ProgramOnly
import remex.annotation.Service
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * The id of the kotlinx-datetime service.
 */
public const val DATETIME_SERVICE: String = "remex.kotlinx.datetime.DatetimeService"

/**
 * kotlinx-datetime in programs: the functions and the properties of its types, which a program
 * calls with capitalized names, like `date.DayOfWeek` or `date.Plus(days, unit)`.
 *
 * A service that lists it in its `dependencies` takes and returns the types of kotlinx-datetime
 * like any value:
 *
 * ```kotlin
 * @Service(id = "app.Notes", dependencies = [DatetimeService::class])
 * interface NotesService {
 *
 *     fun dueOn(day: LocalDate): List<Note>
 * }
 * ```
 *
 * Each declaration behaves like its counterpart of kotlinx-datetime, failures included. It runs
 * on the server, so `TimeZoneContext.System` and `Clock.System` are those of the server.
 */
@Service(
    id = DATETIME_SERVICE,
    composites = [
        Composite(LocalDate::class, LocalDateMapper::class),
        Composite(LocalTime::class, LocalTimeMapper::class),
        Composite(LocalDateTime::class, LocalDateTimeMapper::class),
        Composite(YearMonth::class, YearMonthMapper::class),
        Composite(LocalIsoWeekDate::class, LocalIsoWeekDateMapper::class),
        Composite(UtcOffset::class, UtcOffsetMapper::class),
        Composite(TimeZone::class, TimeZoneMapper::class),
        Composite(TransitionHandler::class, TransitionHandlerMapper::class),
        Composite(DateTimePeriod::class, DateTimePeriodMapper::class),
        Composite(DateTimeUnit::class, DateTimeUnitMapper::class)
    ],
    faults = [
        DateTimeArithmeticException::class,
        IllegalTimeZoneException::class
    ]
)
@ProgramOnly
public interface DatetimeService {

    ///////////////////////////////////////////////////////////////////////////
    // LocalDate
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Creates the date of a [year], a [month] from 1 to 12 and a [day] of that month.
     */
    public fun LocalDate(year: Int, month: Int, day: Int): LocalDate

    /**
     * Creates the date of a [year], a [month] and a [day] of that month.
     */
    public fun LocalDate(year: Int, month: Month, day: Int): LocalDate

    /**
     * Creates the date of a [year], a [month] from 1 to 12 and a [day], or returns `null` if no
     * such date exists.
     */
    public fun LocalDate.Companion.orNull(year: Int, month: Int, day: Int): LocalDate?

    /**
     * Creates the date of a [year], a [month] and a [day], or returns `null` if no such date
     * exists.
     */
    public fun LocalDate.Companion.orNull(year: Int, month: Month, day: Int): LocalDate?

    /**
     * Parses a date in the ISO 8601 format, like `2026-12-22`.
     */
    public fun LocalDate.Companion.parse(input: String): LocalDate

    /**
     * Parses a date in the ISO 8601 format, or returns `null` if [input] is not one.
     */
    public fun LocalDate.Companion.parseOrNull(input: String): LocalDate?

    /**
     * Parses a date written with a Unicode pattern, like `dd/MM/yyyy`.
     */
    @FormatStringsInDatetimeFormats
    public fun LocalDate.Companion.parse(input: String, unicodePattern: String): LocalDate

    /**
     * Parses a date written with a Unicode pattern, or returns `null` if [input] does not match
     * it.
     */
    @FormatStringsInDatetimeFormats
    public fun LocalDate.Companion.parseOrNull(input: String, unicodePattern: String): LocalDate?

    /**
     * Returns the date that is [epochDays] days from 1970-01-01.
     */
    public fun LocalDate.Companion.fromEpochDays(epochDays: Long): LocalDate

    /**
     * Returns the date that is [epochDays] days from 1970-01-01.
     */
    public fun LocalDate.Companion.fromEpochDays(epochDays: Int): LocalDate

    /**
     * The year of the date.
     */
    public val LocalDate.year: Int

    /**
     * The month of the date.
     */
    public val LocalDate.month: Month

    /**
     * The day of the month, from 1.
     */
    public val LocalDate.day: Int

    /**
     * The day of the week of the date.
     */
    public val LocalDate.dayOfWeek: DayOfWeek

    /**
     * The day of the year, from 1.
     */
    public val LocalDate.dayOfYear: Int

    /**
     * Returns the days from 1970-01-01 to this date.
     */
    public fun LocalDate.toEpochDays(): Long

    /**
     * Writes the date with a Unicode pattern, like `dd/MM/yyyy`.
     */
    @FormatStringsInDatetimeFormats
    public fun LocalDate.format(unicodePattern: String): String

    /**
     * Returns the date-time of this date at the given time.
     */
    public fun LocalDate.atTime(
        hour: Int,
        minute: Int,
        second: Int = 0,
        nanosecond: Int = 0
    ): LocalDateTime

    /**
     * Returns the date-time of this date at [time].
     */
    public fun LocalDate.atTime(time: LocalTime): LocalDateTime

    /**
     * Returns the instant at which this date starts in [timeZone].
     */
    public fun LocalDate.atStartOfDayIn(timeZone: TimeZone): Instant

    /**
     * Returns the date [period] after this one.
     */
    public operator fun LocalDate.plus(period: DatePeriod): LocalDate

    /**
     * Returns the date [period] before this one.
     */
    public operator fun LocalDate.minus(period: DatePeriod): LocalDate

    /**
     * Returns the period from [other] to this date.
     */
    public operator fun LocalDate.minus(other: LocalDate): DatePeriod

    /**
     * Returns the period from this date to [other].
     */
    public fun LocalDate.periodUntil(other: LocalDate): DatePeriod

    /**
     * Returns the period from [other] to this date.
     */
    public fun LocalDate.periodFrom(other: LocalDate): DatePeriod

    /**
     * Returns the whole number of [unit] from this date to [other].
     */
    public fun LocalDate.until(other: LocalDate, unit: DateTimeUnit.DateBased): Long

    /**
     * Returns the number of days from this date to [other].
     */
    public fun LocalDate.daysUntil(other: LocalDate): Int

    /**
     * Returns the whole number of months from this date to [other].
     */
    public fun LocalDate.monthsUntil(other: LocalDate): Int

    /**
     * Returns the whole number of years from this date to [other].
     */
    public fun LocalDate.yearsUntil(other: LocalDate): Int

    /**
     * Returns the date [value] times [unit] after this one.
     */
    public fun LocalDate.plus(value: Int, unit: DateTimeUnit.DateBased): LocalDate

    /**
     * Returns the date [value] times [unit] before this one.
     */
    public fun LocalDate.minus(value: Int, unit: DateTimeUnit.DateBased): LocalDate

    /**
     * Returns the date [value] times [unit] after this one.
     */
    public fun LocalDate.plus(value: Long, unit: DateTimeUnit.DateBased): LocalDate

    /**
     * Returns the date [value] times [unit] before this one.
     */
    public fun LocalDate.minus(value: Long, unit: DateTimeUnit.DateBased): LocalDate

    /**
     * Returns this date if it is a [dayOfWeek], or the last one before it.
     */
    public fun LocalDate.previousOrSame(dayOfWeek: DayOfWeek): LocalDate

    /**
     * Returns this date if it is a [dayOfWeek], or the first one after it.
     */
    public fun LocalDate.nextOrSame(dayOfWeek: DayOfWeek): LocalDate

    /**
     * Returns the last [dayOfWeek] before this date.
     */
    public fun LocalDate.previous(dayOfWeek: DayOfWeek): LocalDate

    /**
     * Returns the first [dayOfWeek] after this date.
     */
    public fun LocalDate.next(dayOfWeek: DayOfWeek): LocalDate

    /**
     * The year and the month of the date.
     */
    public val LocalDate.yearMonth: YearMonth

    /**
     * Returns this date as an ISO week date.
     */
    public fun LocalDate.toLocalIsoWeekDate(): LocalIsoWeekDate

    ///////////////////////////////////////////////////////////////////////////
    // LocalTime
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Creates the time of an [hour], a [minute], a [second] and a [nanosecond] of that second.
     */
    public fun LocalTime(hour: Int, minute: Int, second: Int = 0, nanosecond: Int = 0): LocalTime

    /**
     * Creates the time of the given components, or returns `null` if one is out of its range.
     */
    public fun LocalTime.Companion.orNull(
        hour: Int,
        minute: Int,
        second: Int = 0,
        nanosecond: Int = 0
    ): LocalTime?

    /**
     * Parses a time in the ISO 8601 format, like `10:15:30`.
     */
    public fun LocalTime.Companion.parse(input: String): LocalTime

    /**
     * Parses a time in the ISO 8601 format, or returns `null` if [input] is not one.
     */
    public fun LocalTime.Companion.parseOrNull(input: String): LocalTime?

    /**
     * Parses a time written with a Unicode pattern, like `HH:mm`.
     */
    @FormatStringsInDatetimeFormats
    public fun LocalTime.Companion.parse(input: String, unicodePattern: String): LocalTime

    /**
     * Parses a time written with a Unicode pattern, or returns `null` if [input] does not match
     * it.
     */
    @FormatStringsInDatetimeFormats
    public fun LocalTime.Companion.parseOrNull(input: String, unicodePattern: String): LocalTime?

    /**
     * Returns the time that is [secondOfDay] seconds after the start of the day.
     */
    public fun LocalTime.Companion.fromSecondOfDay(secondOfDay: Int): LocalTime

    /**
     * Returns the time that is [millisecondOfDay] milliseconds after the start of the day.
     */
    public fun LocalTime.Companion.fromMillisecondOfDay(millisecondOfDay: Int): LocalTime

    /**
     * Returns the time that is [nanosecondOfDay] nanoseconds after the start of the day.
     */
    public fun LocalTime.Companion.fromNanosecondOfDay(nanosecondOfDay: Long): LocalTime

    /**
     * The hour of the time, from 0 to 23.
     */
    public val LocalTime.hour: Int

    /**
     * The minute of the hour, from 0 to 59.
     */
    public val LocalTime.minute: Int

    /**
     * The second of the minute, from 0 to 59.
     */
    public val LocalTime.second: Int

    /**
     * The nanosecond of the second.
     */
    public val LocalTime.nanosecond: Int

    /**
     * Returns the seconds from the start of the day to this time.
     */
    public fun LocalTime.toSecondOfDay(): Int

    /**
     * Returns the milliseconds from the start of the day to this time.
     */
    public fun LocalTime.toMillisecondOfDay(): Int

    /**
     * Returns the nanoseconds from the start of the day to this time.
     */
    public fun LocalTime.toNanosecondOfDay(): Long

    /**
     * Writes the time with a Unicode pattern, like `HH:mm`.
     */
    @FormatStringsInDatetimeFormats
    public fun LocalTime.format(unicodePattern: String): String

    /**
     * Returns the date-time of this time on the given date, its [month] from 1 to 12.
     */
    public fun LocalTime.atDate(year: Int, month: Int, day: Int): LocalDateTime

    /**
     * Returns the date-time of this time on the given date.
     */
    public fun LocalTime.atDate(year: Int, month: Month, day: Int): LocalDateTime

    /**
     * Returns the date-time of this time on [date].
     */
    public fun LocalTime.atDate(date: LocalDate): LocalDateTime

    ///////////////////////////////////////////////////////////////////////////
    // LocalDateTime
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Creates the date-time of the given components, its [month] from 1 to 12.
     */
    public fun LocalDateTime(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int = 0,
        nanosecond: Int = 0
    ): LocalDateTime

    /**
     * Creates the date-time of the given components.
     */
    public fun LocalDateTime(
        year: Int,
        month: Month,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int = 0,
        nanosecond: Int = 0
    ): LocalDateTime

    /**
     * Creates the date-time of a [date] and a [time].
     */
    public fun LocalDateTime(date: LocalDate, time: LocalTime): LocalDateTime

    /**
     * Creates the date-time of the given components, its [month] from 1 to 12, or returns `null`
     * if no such date-time exists.
     */
    public fun LocalDateTime.Companion.orNull(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int = 0,
        nanosecond: Int = 0
    ): LocalDateTime?

    /**
     * Creates the date-time of the given components, or returns `null` if no such date-time
     * exists.
     */
    public fun LocalDateTime.Companion.orNull(
        year: Int,
        month: Month,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int = 0,
        nanosecond: Int = 0
    ): LocalDateTime?

    /**
     * Parses a date-time in the ISO 8601 format, like `2026-12-22T10:15:30`.
     */
    public fun LocalDateTime.Companion.parse(input: String): LocalDateTime

    /**
     * Parses a date-time in the ISO 8601 format, or returns `null` if [input] is not one.
     */
    public fun LocalDateTime.Companion.parseOrNull(input: String): LocalDateTime?

    /**
     * Parses a date-time written with a Unicode pattern, like `dd/MM/yyyy HH:mm`.
     */
    @FormatStringsInDatetimeFormats
    public fun LocalDateTime.Companion.parse(input: String, unicodePattern: String): LocalDateTime

    /**
     * Parses a date-time written with a Unicode pattern, or returns `null` if [input] does not
     * match it.
     */
    @FormatStringsInDatetimeFormats
    public fun LocalDateTime.Companion.parseOrNull(
        input: String,
        unicodePattern: String
    ): LocalDateTime?

    /**
     * The year of the date-time.
     */
    public val LocalDateTime.year: Int

    /**
     * The month of the date-time.
     */
    public val LocalDateTime.month: Month

    /**
     * The day of the month, from 1.
     */
    public val LocalDateTime.day: Int

    /**
     * The day of the week of the date-time.
     */
    public val LocalDateTime.dayOfWeek: DayOfWeek

    /**
     * The day of the year, from 1.
     */
    public val LocalDateTime.dayOfYear: Int

    /**
     * The hour of the date-time, from 0 to 23.
     */
    public val LocalDateTime.hour: Int

    /**
     * The minute of the hour, from 0 to 59.
     */
    public val LocalDateTime.minute: Int

    /**
     * The second of the minute, from 0 to 59.
     */
    public val LocalDateTime.second: Int

    /**
     * The nanosecond of the second.
     */
    public val LocalDateTime.nanosecond: Int

    /**
     * The date of the date-time.
     */
    public val LocalDateTime.date: LocalDate

    /**
     * The time of the date-time.
     */
    public val LocalDateTime.time: LocalTime

    /**
     * Writes the date-time with a Unicode pattern, like `dd/MM/yyyy HH:mm`.
     */
    @FormatStringsInDatetimeFormats
    public fun LocalDateTime.format(unicodePattern: String): String

    /**
     * Returns the instant of this date-time in [timeZone]. [onTransition] decides for a date-time
     * that the clocks of the zone skipped or showed twice, and [utcOffset] is the offset to
     * prefer then.
     */
    public fun LocalDateTime.toInstant(
        timeZone: TimeZone,
        onTransition: TransitionHandler,
        utcOffset: UtcOffset? = null
    ): Instant

    /**
     * Returns the instant of this date-time in a time zone of a fixed offset.
     */
    public fun LocalDateTime.toInstant(timeZone: FixedOffsetTimeZone): Instant

    /**
     * Returns the instant of this date-time at [offset] from UTC.
     */
    public fun LocalDateTime.toInstant(offset: UtcOffset): Instant

    ///////////////////////////////////////////////////////////////////////////
    // YearMonth
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Creates the month of a [year], its [month] from 1 to 12.
     */
    public fun YearMonth(year: Int, month: Int): YearMonth

    /**
     * Creates the [month] of a [year].
     */
    public fun YearMonth(year: Int, month: Month): YearMonth

    /**
     * Creates the month of a [year], its [month] from 1 to 12, or returns `null` if it is out of
     * range.
     */
    public fun YearMonth.Companion.orNull(year: Int, month: Int): YearMonth?

    /**
     * Creates the [month] of a [year], or returns `null` if the year is out of range.
     */
    public fun YearMonth.Companion.orNull(year: Int, month: Month): YearMonth?

    /**
     * Parses a year and a month in the ISO 8601 format, like `2026-12`.
     */
    public fun YearMonth.Companion.parse(input: String): YearMonth

    /**
     * Parses a year and a month in the ISO 8601 format, or returns `null` if [input] is not one.
     */
    public fun YearMonth.Companion.parseOrNull(input: String): YearMonth?

    /**
     * Parses a year and a month written with a Unicode pattern, like `MM/yyyy`.
     */
    @FormatStringsInDatetimeFormats
    public fun YearMonth.Companion.parse(input: String, unicodePattern: String): YearMonth

    /**
     * Parses a year and a month written with a Unicode pattern, or returns `null` if [input] does
     * not match it.
     */
    @FormatStringsInDatetimeFormats
    public fun YearMonth.Companion.parseOrNull(input: String, unicodePattern: String): YearMonth?

    /**
     * The year.
     */
    public val YearMonth.year: Int

    /**
     * The month.
     */
    public val YearMonth.month: Month

    /**
     * The first day of the month.
     */
    public val YearMonth.firstDay: LocalDate

    /**
     * The last day of the month.
     */
    public val YearMonth.lastDay: LocalDate

    /**
     * The number of days of the month.
     */
    public val YearMonth.numberOfDays: Int

    /**
     * Writes the year and the month with a Unicode pattern, like `MM/yyyy`.
     */
    @FormatStringsInDatetimeFormats
    public fun YearMonth.format(unicodePattern: String): String

    /**
     * Returns the date of the [day] of this month.
     */
    public fun YearMonth.onDay(day: Int): LocalDate

    /**
     * Returns the whole number of years from this month to [other].
     */
    public fun YearMonth.yearsUntil(other: YearMonth): Int

    /**
     * Returns the number of months from this month to [other].
     */
    public fun YearMonth.monthsUntil(other: YearMonth): Int

    /**
     * Returns the whole number of [unit] from this month to [other].
     */
    public fun YearMonth.until(other: YearMonth, unit: DateTimeUnit.MonthBased): Long

    /**
     * Returns the same month of the next year.
     */
    public fun YearMonth.plusYear(): YearMonth

    /**
     * Returns the same month of the previous year.
     */
    public fun YearMonth.minusYear(): YearMonth

    /**
     * Returns the next month.
     */
    public fun YearMonth.plusMonth(): YearMonth

    /**
     * Returns the previous month.
     */
    public fun YearMonth.minusMonth(): YearMonth

    /**
     * Returns the month [value] times [unit] after this one.
     */
    public fun YearMonth.plus(value: Int, unit: DateTimeUnit.MonthBased): YearMonth

    /**
     * Returns the month [value] times [unit] before this one.
     */
    public fun YearMonth.minus(value: Int, unit: DateTimeUnit.MonthBased): YearMonth

    /**
     * Returns the month [value] times [unit] after this one.
     */
    public fun YearMonth.plus(value: Long, unit: DateTimeUnit.MonthBased): YearMonth

    /**
     * Returns the month [value] times [unit] before this one.
     */
    public fun YearMonth.minus(value: Long, unit: DateTimeUnit.MonthBased): YearMonth

    ///////////////////////////////////////////////////////////////////////////
    // LocalIsoWeekDate
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Creates the date of a [dayOfWeek] of a week of an ISO week year.
     */
    public fun LocalIsoWeekDate(
        isoWeekYear: Int,
        isoWeekNumber: Int,
        dayOfWeek: DayOfWeek
    ): LocalIsoWeekDate

    /**
     * Creates the date of a day of a week of an ISO week year, its [dayOfWeek] from 1 for Monday
     * to 7 for Sunday.
     */
    public fun LocalIsoWeekDate(
        isoWeekYear: Int,
        isoWeekNumber: Int,
        dayOfWeek: Int
    ): LocalIsoWeekDate

    /**
     * Creates the date of a [dayOfWeek] of a week of an ISO week year, or returns `null` if no
     * such date exists.
     */
    public fun LocalIsoWeekDate.Companion.orNull(
        isoWeekYear: Int,
        isoWeekNumber: Int,
        dayOfWeek: DayOfWeek
    ): LocalIsoWeekDate?

    /**
     * Creates the date of a day of a week of an ISO week year, its [dayOfWeek] from 1 to 7, or
     * returns `null` if no such date exists.
     */
    public fun LocalIsoWeekDate.Companion.orNull(
        isoWeekYear: Int,
        isoWeekNumber: Int,
        dayOfWeek: Int
    ): LocalIsoWeekDate?

    /**
     * Parses an ISO week date, like `2026-W52-2`.
     */
    public fun LocalIsoWeekDate.Companion.parse(isoString: String): LocalIsoWeekDate

    /**
     * Parses an ISO week date, or returns `null` if [isoString] is not one.
     */
    public fun LocalIsoWeekDate.Companion.parseOrNull(isoString: String): LocalIsoWeekDate?

    /**
     * The ISO week year, which differs from the year of the date around the new year.
     */
    public val LocalIsoWeekDate.isoWeekYear: Int

    /**
     * The number of the week in its ISO week year, from 1.
     */
    public val LocalIsoWeekDate.isoWeekNumber: Int

    /**
     * The day of the week.
     */
    public val LocalIsoWeekDate.dayOfWeek: DayOfWeek

    /**
     * Returns this ISO week date as a date.
     */
    public fun LocalIsoWeekDate.toLocalDate(): LocalDate

    ///////////////////////////////////////////////////////////////////////////
    // Month and DayOfWeek
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns the month of a [number] from 1 for January to 12 for December.
     */
    public fun Month(number: Int): Month

    /**
     * The number of the month, from 1 for January to 12 for December.
     */
    public val Month.number: Int

    /**
     * Returns the day of the week of an [isoDayNumber] from 1 for Monday to 7 for Sunday.
     */
    public fun DayOfWeek(isoDayNumber: Int): DayOfWeek

    /**
     * The number of the day, from 1 for Monday to 7 for Sunday.
     */
    public val DayOfWeek.isoDayNumber: Int

    ///////////////////////////////////////////////////////////////////////////
    // UtcOffset
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Creates the offset from UTC of the given [hours], [minutes] and [seconds].
     */
    public fun UtcOffset(hours: Int? = null, minutes: Int? = null, seconds: Int? = null): UtcOffset

    /**
     * Creates the offset from UTC of the given components, or returns `null` if they make none.
     */
    public fun UtcOffset.Companion.orNull(
        hours: Int? = null,
        minutes: Int? = null,
        seconds: Int? = null
    ): UtcOffset?

    /**
     * Parses an offset in the ISO 8601 format, like `+01:00` or `Z`.
     */
    public fun UtcOffset.Companion.parse(input: String): UtcOffset

    /**
     * Parses an offset in the ISO 8601 format, or returns `null` if [input] is not one.
     */
    public fun UtcOffset.Companion.parseOrNull(input: String): UtcOffset?

    /**
     * The seconds from UTC to this offset.
     */
    public val UtcOffset.totalSeconds: Int

    /**
     * Returns the time zone that always has this offset.
     */
    public fun UtcOffset.asTimeZone(): FixedOffsetTimeZone

    ///////////////////////////////////////////////////////////////////////////
    // TimeZone
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns the time zone of an [id] like `Europe/Paris`, from the time zones of the server.
     */
    public fun TimeZoneContext.System.get(id: String): TimeZone

    /**
     * Returns the time zone of an [id], or `null` if the server does not know it.
     */
    public fun TimeZoneContext.System.getOrNull(id: String): TimeZone?

    /**
     * Returns the ids of the time zones that the server knows.
     */
    public fun TimeZoneContext.System.availableZoneIds(): Set<String>

    /**
     * Returns the id of the time zone of the server.
     */
    public fun TimeZoneContext.System.currentTimeZoneId(): String

    /**
     * Returns the time zone of the server.
     */
    public fun TimeZoneContext.System.currentTimeZone(): TimeZone

    /**
     * Creates the time zone that always has [offset].
     */
    public fun FixedOffsetTimeZone(offset: UtcOffset): FixedOffsetTimeZone

    /**
     * The id of the time zone, like `Europe/Paris`.
     */
    public val TimeZone.id: String

    /**
     * Returns the offset from UTC of this time zone at [instant].
     */
    public fun TimeZone.offsetAt(instant: Instant): UtcOffset

    /**
     * Returns the offset from UTC of this time zone at [instant] without its daylight saving
     * time.
     */
    public fun TimeZone.standardOffsetAt(instant: Instant): UtcOffset

    /**
     * The offset from UTC that the time zone always has.
     */
    public val FixedOffsetTimeZone.offset: UtcOffset

    ///////////////////////////////////////////////////////////////////////////
    // Instant
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns the date-time that the clocks of [timeZone] show at this instant.
     */
    public fun Instant.toLocalDateTime(timeZone: TimeZone): LocalDateTime

    /**
     * Returns the offset from UTC of [timeZone] at this instant.
     */
    public fun Instant.offsetIn(timeZone: TimeZone): UtcOffset

    /**
     * Returns the instant [period] after this one, counted in [timeZone].
     */
    public fun Instant.plus(
        period: DateTimePeriod,
        timeZone: TimeZone,
        onTransition: TransitionHandler = TransitionHandler.USE_OFFSET_BEFORE
    ): Instant

    /**
     * Returns the instant [period] before this one, counted in [timeZone].
     */
    public fun Instant.minus(
        period: DateTimePeriod,
        timeZone: TimeZone,
        onTransition: TransitionHandler = TransitionHandler.USE_OFFSET_BEFORE
    ): Instant

    /**
     * Returns the period from this instant to [other], counted in [timeZone].
     */
    public fun Instant.periodUntil(
        other: Instant,
        timeZone: TimeZone,
        onTransition: TransitionHandler = TransitionHandler.USE_OFFSET_BEFORE
    ): DateTimePeriod

    /**
     * Returns the period from [other] to this instant, counted in [timeZone].
     */
    public fun Instant.periodFrom(
        other: Instant,
        timeZone: TimeZone,
        onTransition: TransitionHandler = TransitionHandler.USE_OFFSET_BEFORE
    ): DateTimePeriod

    /**
     * Returns the whole number of [unit] from this instant to [other], counted in [timeZone].
     */
    public fun Instant.until(
        other: Instant,
        unit: DateTimeUnit,
        timeZone: TimeZone,
        onTransition: TransitionHandler = TransitionHandler.USE_OFFSET_BEFORE
    ): Long

    /**
     * Returns the whole number of [unit] from this instant to [other].
     */
    public fun Instant.until(other: Instant, unit: DateTimeUnit.TimeBased): Long

    /**
     * Returns the whole number of days from this instant to [other], counted in [timeZone].
     */
    public fun Instant.daysUntil(
        other: Instant,
        timeZone: TimeZone,
        onTransition: TransitionHandler = TransitionHandler.USE_OFFSET_BEFORE
    ): Int

    /**
     * Returns the whole number of months from this instant to [other], counted in [timeZone].
     */
    public fun Instant.monthsUntil(
        other: Instant,
        timeZone: TimeZone,
        onTransition: TransitionHandler = TransitionHandler.USE_OFFSET_BEFORE
    ): Int

    /**
     * Returns the whole number of years from this instant to [other], counted in [timeZone].
     */
    public fun Instant.yearsUntil(
        other: Instant,
        timeZone: TimeZone,
        onTransition: TransitionHandler = TransitionHandler.USE_OFFSET_BEFORE
    ): Int

    /**
     * Returns the instant [value] times [unit] after this one, counted in [timeZone].
     */
    public fun Instant.plus(
        value: Int,
        unit: DateTimeUnit,
        timeZone: TimeZone,
        onTransition: TransitionHandler = TransitionHandler.USE_OFFSET_BEFORE
    ): Instant

    /**
     * Returns the instant [value] times [unit] before this one, counted in [timeZone].
     */
    public fun Instant.minus(
        value: Int,
        unit: DateTimeUnit,
        timeZone: TimeZone,
        onTransition: TransitionHandler = TransitionHandler.USE_OFFSET_BEFORE
    ): Instant

    /**
     * Returns the instant [value] times [unit] after this one.
     */
    public fun Instant.plus(value: Int, unit: DateTimeUnit.TimeBased): Instant

    /**
     * Returns the instant [value] times [unit] before this one.
     */
    public fun Instant.minus(value: Int, unit: DateTimeUnit.TimeBased): Instant

    /**
     * Returns the instant [value] times [unit] after this one, counted in [timeZone].
     */
    public fun Instant.plus(
        value: Long,
        unit: DateTimeUnit,
        timeZone: TimeZone,
        onTransition: TransitionHandler = TransitionHandler.USE_OFFSET_BEFORE
    ): Instant

    /**
     * Returns the instant [value] times [unit] before this one, counted in [timeZone].
     */
    public fun Instant.minus(
        value: Long,
        unit: DateTimeUnit,
        timeZone: TimeZone,
        onTransition: TransitionHandler = TransitionHandler.USE_OFFSET_BEFORE
    ): Instant

    /**
     * Returns the instant [value] times [unit] after this one.
     */
    public fun Instant.plus(value: Long, unit: DateTimeUnit.TimeBased): Instant

    /**
     * Returns the instant [value] times [unit] before this one.
     */
    public fun Instant.minus(value: Long, unit: DateTimeUnit.TimeBased): Instant

    /**
     * Returns the whole number of [unit] from [other] to this instant, counted in [timeZone].
     */
    public fun Instant.minus(
        other: Instant,
        unit: DateTimeUnit,
        timeZone: TimeZone,
        onTransition: TransitionHandler = TransitionHandler.USE_OFFSET_BEFORE
    ): Long

    /**
     * Returns the whole number of [unit] from [other] to this instant.
     */
    public fun Instant.minus(other: Instant, unit: DateTimeUnit.TimeBased): Long

    ///////////////////////////////////////////////////////////////////////////
    // Clock
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns the date that the clocks of [timeZone] show now, on the clock of the server.
     */
    public fun Clock.System.todayIn(timeZone: TimeZone): LocalDate

    ///////////////////////////////////////////////////////////////////////////
    // DateTimePeriod
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Creates the period of the given components. Without hours, minutes, seconds and
     * nanoseconds, it is a `DatePeriod`.
     */
    public fun DateTimePeriod(
        years: Int = 0,
        months: Int = 0,
        days: Int = 0,
        hours: Int = 0,
        minutes: Int = 0,
        seconds: Int = 0,
        nanoseconds: Long = 0
    ): DateTimePeriod

    /**
     * Creates the period of the given [years], [months] and [days].
     */
    public fun DatePeriod(years: Int = 0, months: Int = 0, days: Int = 0): DatePeriod

    /**
     * Parses a period in the ISO 8601 format, like `P1Y2M3DT4H`.
     */
    public fun DateTimePeriod.Companion.parse(text: String): DateTimePeriod

    /**
     * Parses a period in the ISO 8601 format, or returns `null` if [text] is not one.
     */
    public fun DateTimePeriod.Companion.parseOrNull(text: String): DateTimePeriod?

    /**
     * Parses a period of years, months and days in the ISO 8601 format, like `P1Y2M3D`.
     */
    public fun DatePeriod.Companion.parse(text: String): DatePeriod

    /**
     * Parses a period of years, months and days in the ISO 8601 format, or returns `null` if
     * [text] is not one.
     */
    public fun DatePeriod.Companion.parseOrNull(text: String): DatePeriod?

    /**
     * The whole years of the period.
     */
    public val DateTimePeriod.years: Int

    /**
     * The months of the period beyond its years.
     */
    public val DateTimePeriod.months: Int

    /**
     * The days of the period.
     */
    public val DateTimePeriod.days: Int

    /**
     * The whole hours of the period.
     */
    public val DateTimePeriod.hours: Int

    /**
     * The minutes of the period beyond its hours.
     */
    public val DateTimePeriod.minutes: Int

    /**
     * The seconds of the period beyond its minutes.
     */
    public val DateTimePeriod.seconds: Int

    /**
     * The nanoseconds of the period beyond its seconds.
     */
    public val DateTimePeriod.nanoseconds: Int

    /**
     * Returns this duration as a period of hours, minutes, seconds and nanoseconds.
     */
    public fun Duration.toDateTimePeriod(): DateTimePeriod

    ///////////////////////////////////////////////////////////////////////////
    // DateTimeUnit
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns the unit [scalar] times as long as this one.
     */
    public operator fun DateTimeUnit.times(scalar: Int): DateTimeUnit

    /**
     * Returns the unit [scalar] times as long as this one.
     */
    public operator fun DateTimeUnit.TimeBased.times(scalar: Int): DateTimeUnit.TimeBased

    /**
     * Returns the unit [scalar] times as long as this one.
     */
    public operator fun DateTimeUnit.DayBased.times(scalar: Int): DateTimeUnit.DayBased

    /**
     * Returns the unit [scalar] times as long as this one.
     */
    public operator fun DateTimeUnit.MonthBased.times(scalar: Int): DateTimeUnit.MonthBased

    /**
     * The length of the unit, in nanoseconds.
     */
    public val DateTimeUnit.TimeBased.nanoseconds: Long

    /**
     * The length of the unit, as a duration.
     */
    public val DateTimeUnit.TimeBased.duration: Duration

    /**
     * The length of the unit, in days.
     */
    public val DateTimeUnit.DayBased.days: Int

    /**
     * The length of the unit, in months.
     */
    public val DateTimeUnit.MonthBased.months: Int
}
