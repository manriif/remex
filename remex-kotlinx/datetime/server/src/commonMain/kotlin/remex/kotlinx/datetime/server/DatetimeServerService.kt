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
package remex.kotlinx.datetime.server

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
import kotlinx.datetime.asTimeZone
import kotlinx.datetime.atDate
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.format
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.minusMonth
import kotlinx.datetime.minusYear
import kotlinx.datetime.monthsUntil
import kotlinx.datetime.next
import kotlinx.datetime.nextOrSame
import kotlinx.datetime.number
import kotlinx.datetime.offsetIn
import kotlinx.datetime.onDay
import kotlinx.datetime.parseOrNull
import kotlinx.datetime.periodFrom
import kotlinx.datetime.periodUntil
import kotlinx.datetime.plus
import kotlinx.datetime.plusMonth
import kotlinx.datetime.plusYear
import kotlinx.datetime.previous
import kotlinx.datetime.previousOrSame
import kotlinx.datetime.toDateTimePeriod
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.toLocalIsoWeekDate
import kotlinx.datetime.todayIn
import kotlinx.datetime.until
import kotlinx.datetime.yearMonth
import kotlinx.datetime.yearsUntil
import remex.annotation.ServerService
import remex.kotlinx.datetime.DatetimeFaults
import remex.kotlinx.datetime.DatetimeService
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * The server side of the kotlinx-datetime service, which runs each function with
 * kotlinx-datetime itself. A server service lists it in its `dependencies`, or a server
 * environment among its services.
 *
 * ```kotlin
 * @ServerService(NotesService::class, dependencies = [DatetimeServerService::class])
 * class NotesServerService
 * ```
 *
 * It is open, so that an application overrides what it must decide itself, like the time zone
 * that `currentTimeZone` gives to its clients.
 */
@OptIn(FormatStringsInDatetimeFormats::class)
@ServerService(DatetimeService::class)
public open class DatetimeServerService : DatetimeFaults {

    ///////////////////////////////////////////////////////////////////////////
    // LocalDate
    ///////////////////////////////////////////////////////////////////////////

    override fun LocalDate(year: Int, month: Int, day: Int): LocalDate =
        kotlinx.datetime.LocalDate(year, month, day)

    override fun LocalDate(year: Int, month: Month, day: Int): LocalDate =
        kotlinx.datetime.LocalDate(year, month, day)

    override fun orNull(
        receiver: LocalDate.Companion,
        year: Int,
        month: Int,
        day: Int
    ): LocalDate? = receiver.orNull(year, month, day)

    override fun orNull(
        receiver: LocalDate.Companion,
        year: Int,
        month: Month,
        day: Int
    ): LocalDate? = receiver.orNull(year, month, day)

    override fun parse(receiver: LocalDate.Companion, input: String): LocalDate =
        receiver.parse(input)

    override fun parseOrNull(receiver: LocalDate.Companion, input: String): LocalDate? =
        receiver.parseOrNull(input)

    override fun parse(
        receiver: LocalDate.Companion,
        input: String,
        unicodePattern: String
    ): LocalDate = receiver.parse(input, receiver.Format { byUnicodePattern(unicodePattern) })

    override fun parseOrNull(
        receiver: LocalDate.Companion,
        input: String,
        unicodePattern: String
    ): LocalDate? =
        receiver.parseOrNull(input, receiver.Format { byUnicodePattern(unicodePattern) })

    override fun fromEpochDays(receiver: LocalDate.Companion, epochDays: Long): LocalDate =
        receiver.fromEpochDays(epochDays)

    override fun fromEpochDays(receiver: LocalDate.Companion, epochDays: Int): LocalDate =
        receiver.fromEpochDays(epochDays)

    override fun year(receiver: LocalDate): Int = receiver.year

    override fun month(receiver: LocalDate): Month = receiver.month

    override fun day(receiver: LocalDate): Int = receiver.day

    override fun dayOfWeek(receiver: LocalDate): DayOfWeek = receiver.dayOfWeek

    override fun dayOfYear(receiver: LocalDate): Int = receiver.dayOfYear

    override fun toEpochDays(receiver: LocalDate): Long = receiver.toEpochDays()

    override fun format(receiver: LocalDate, unicodePattern: String): String =
        receiver.format(LocalDate.Format { byUnicodePattern(unicodePattern) })

    override fun atTime(
        receiver: LocalDate,
        hour: Int,
        minute: Int,
        second: Int,
        nanosecond: Int
    ): LocalDateTime = receiver.atTime(hour, minute, second, nanosecond)

    override fun atTime(receiver: LocalDate, time: LocalTime): LocalDateTime = receiver.atTime(time)

    override fun atStartOfDayIn(receiver: LocalDate, timeZone: TimeZone): Instant =
        receiver.atStartOfDayIn(timeZone)

    override fun plus(receiver: LocalDate, period: DatePeriod): LocalDate = receiver + period

    override fun minus(receiver: LocalDate, period: DatePeriod): LocalDate = receiver - period

    override fun minus(receiver: LocalDate, other: LocalDate): DatePeriod = receiver - other

    override fun periodUntil(receiver: LocalDate, other: LocalDate): DatePeriod =
        receiver.periodUntil(other)

    override fun periodFrom(receiver: LocalDate, other: LocalDate): DatePeriod =
        receiver.periodFrom(other)

    override fun until(receiver: LocalDate, other: LocalDate, unit: DateTimeUnit.DateBased): Long =
        receiver.until(other, unit)

    override fun daysUntil(receiver: LocalDate, other: LocalDate): Int = receiver.daysUntil(other)

    override fun monthsUntil(receiver: LocalDate, other: LocalDate): Int =
        receiver.monthsUntil(other)

    override fun yearsUntil(receiver: LocalDate, other: LocalDate): Int = receiver.yearsUntil(other)

    override fun plus(receiver: LocalDate, value: Int, unit: DateTimeUnit.DateBased): LocalDate =
        receiver.plus(value, unit)

    override fun minus(receiver: LocalDate, value: Int, unit: DateTimeUnit.DateBased): LocalDate =
        receiver.minus(value, unit)

    override fun plus(receiver: LocalDate, value: Long, unit: DateTimeUnit.DateBased): LocalDate =
        receiver.plus(value, unit)

    override fun minus(receiver: LocalDate, value: Long, unit: DateTimeUnit.DateBased): LocalDate =
        receiver.minus(value, unit)

    override fun previousOrSame(receiver: LocalDate, dayOfWeek: DayOfWeek): LocalDate =
        receiver.previousOrSame(dayOfWeek)

    override fun nextOrSame(receiver: LocalDate, dayOfWeek: DayOfWeek): LocalDate =
        receiver.nextOrSame(dayOfWeek)

    override fun previous(receiver: LocalDate, dayOfWeek: DayOfWeek): LocalDate =
        receiver.previous(dayOfWeek)

    override fun next(receiver: LocalDate, dayOfWeek: DayOfWeek): LocalDate =
        receiver.next(dayOfWeek)

    override fun yearMonth(receiver: LocalDate): YearMonth = receiver.yearMonth

    override fun toLocalIsoWeekDate(receiver: LocalDate): LocalIsoWeekDate =
        receiver.toLocalIsoWeekDate()

    ///////////////////////////////////////////////////////////////////////////
    // LocalTime
    ///////////////////////////////////////////////////////////////////////////

    override fun LocalTime(hour: Int, minute: Int, second: Int, nanosecond: Int): LocalTime =
        kotlinx.datetime.LocalTime(hour, minute, second, nanosecond)

    override fun orNull(
        receiver: LocalTime.Companion,
        hour: Int,
        minute: Int,
        second: Int,
        nanosecond: Int
    ): LocalTime? = receiver.orNull(hour, minute, second, nanosecond)

    override fun parse(receiver: LocalTime.Companion, input: String): LocalTime =
        receiver.parse(input)

    override fun parseOrNull(receiver: LocalTime.Companion, input: String): LocalTime? =
        receiver.parseOrNull(input)

    override fun parse(
        receiver: LocalTime.Companion,
        input: String,
        unicodePattern: String
    ): LocalTime = receiver.parse(input, receiver.Format { byUnicodePattern(unicodePattern) })

    override fun parseOrNull(
        receiver: LocalTime.Companion,
        input: String,
        unicodePattern: String
    ): LocalTime? =
        receiver.parseOrNull(input, receiver.Format { byUnicodePattern(unicodePattern) })

    override fun fromSecondOfDay(receiver: LocalTime.Companion, secondOfDay: Int): LocalTime =
        receiver.fromSecondOfDay(secondOfDay)

    override fun fromMillisecondOfDay(
        receiver: LocalTime.Companion,
        millisecondOfDay: Int
    ): LocalTime = receiver.fromMillisecondOfDay(millisecondOfDay)

    override fun fromNanosecondOfDay(
        receiver: LocalTime.Companion,
        nanosecondOfDay: Long
    ): LocalTime = receiver.fromNanosecondOfDay(nanosecondOfDay)

    override fun hour(receiver: LocalTime): Int = receiver.hour

    override fun minute(receiver: LocalTime): Int = receiver.minute

    override fun second(receiver: LocalTime): Int = receiver.second

    override fun nanosecond(receiver: LocalTime): Int = receiver.nanosecond

    override fun toSecondOfDay(receiver: LocalTime): Int = receiver.toSecondOfDay()

    override fun toMillisecondOfDay(receiver: LocalTime): Int = receiver.toMillisecondOfDay()

    override fun toNanosecondOfDay(receiver: LocalTime): Long = receiver.toNanosecondOfDay()

    override fun format(receiver: LocalTime, unicodePattern: String): String =
        receiver.format(LocalTime.Format { byUnicodePattern(unicodePattern) })

    override fun atDate(receiver: LocalTime, year: Int, month: Int, day: Int): LocalDateTime =
        receiver.atDate(year, month, day)

    override fun atDate(receiver: LocalTime, year: Int, month: Month, day: Int): LocalDateTime =
        receiver.atDate(year, month, day)

    override fun atDate(receiver: LocalTime, date: LocalDate): LocalDateTime = receiver.atDate(date)

    ///////////////////////////////////////////////////////////////////////////
    // LocalDateTime
    ///////////////////////////////////////////////////////////////////////////

    override fun LocalDateTime(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int,
        nanosecond: Int
    ): LocalDateTime = kotlinx.datetime.LocalDateTime(
        year = year,
        month = month,
        day = day,
        hour = hour,
        minute = minute,
        second = second,
        nanosecond = nanosecond
    )

    override fun LocalDateTime(
        year: Int,
        month: Month,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int,
        nanosecond: Int
    ): LocalDateTime = kotlinx.datetime.LocalDateTime(
        year = year,
        month = month,
        day = day,
        hour = hour,
        minute = minute,
        second = second,
        nanosecond = nanosecond
    )

    override fun LocalDateTime(date: LocalDate, time: LocalTime): LocalDateTime =
        kotlinx.datetime.LocalDateTime(date, time)

    override fun orNull(
        receiver: LocalDateTime.Companion,
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int,
        nanosecond: Int
    ): LocalDateTime? = receiver.orNull(year, month, day, hour, minute, second, nanosecond)

    override fun orNull(
        receiver: LocalDateTime.Companion,
        year: Int,
        month: Month,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int,
        nanosecond: Int
    ): LocalDateTime? = receiver.orNull(year, month, day, hour, minute, second, nanosecond)

    override fun parse(receiver: LocalDateTime.Companion, input: String): LocalDateTime =
        receiver.parse(input)

    override fun parseOrNull(receiver: LocalDateTime.Companion, input: String): LocalDateTime? =
        receiver.parseOrNull(input)

    override fun parse(
        receiver: LocalDateTime.Companion,
        input: String,
        unicodePattern: String
    ): LocalDateTime = receiver.parse(input, receiver.Format { byUnicodePattern(unicodePattern) })

    override fun parseOrNull(
        receiver: LocalDateTime.Companion,
        input: String,
        unicodePattern: String
    ): LocalDateTime? =
        receiver.parseOrNull(input, receiver.Format { byUnicodePattern(unicodePattern) })

    override fun year(receiver: LocalDateTime): Int = receiver.year

    override fun month(receiver: LocalDateTime): Month = receiver.month

    override fun day(receiver: LocalDateTime): Int = receiver.day

    override fun dayOfWeek(receiver: LocalDateTime): DayOfWeek = receiver.dayOfWeek

    override fun dayOfYear(receiver: LocalDateTime): Int = receiver.dayOfYear

    override fun hour(receiver: LocalDateTime): Int = receiver.hour

    override fun minute(receiver: LocalDateTime): Int = receiver.minute

    override fun second(receiver: LocalDateTime): Int = receiver.second

    override fun nanosecond(receiver: LocalDateTime): Int = receiver.nanosecond

    override fun date(receiver: LocalDateTime): LocalDate = receiver.date

    override fun time(receiver: LocalDateTime): LocalTime = receiver.time

    override fun format(receiver: LocalDateTime, unicodePattern: String): String =
        receiver.format(LocalDateTime.Format { byUnicodePattern(unicodePattern) })

    override fun toInstant(
        receiver: LocalDateTime,
        timeZone: TimeZone,
        onTransition: TransitionHandler,
        utcOffset: UtcOffset?
    ): Instant = receiver.toInstant(timeZone, onTransition, utcOffset)

    override fun toInstant(receiver: LocalDateTime, timeZone: FixedOffsetTimeZone): Instant =
        receiver.toInstant(timeZone)

    override fun toInstant(receiver: LocalDateTime, offset: UtcOffset): Instant =
        receiver.toInstant(offset)

    ///////////////////////////////////////////////////////////////////////////
    // YearMonth
    ///////////////////////////////////////////////////////////////////////////

    override fun YearMonth(year: Int, month: Int): YearMonth =
        kotlinx.datetime.YearMonth(year, month)

    override fun YearMonth(year: Int, month: Month): YearMonth =
        kotlinx.datetime.YearMonth(year, month)

    override fun orNull(receiver: YearMonth.Companion, year: Int, month: Int): YearMonth? =
        receiver.orNull(year, month)

    override fun orNull(receiver: YearMonth.Companion, year: Int, month: Month): YearMonth? =
        receiver.orNull(year, month)

    override fun parse(receiver: YearMonth.Companion, input: String): YearMonth =
        receiver.parse(input)

    override fun parseOrNull(receiver: YearMonth.Companion, input: String): YearMonth? =
        receiver.parseOrNull(input)

    override fun parse(
        receiver: YearMonth.Companion,
        input: String,
        unicodePattern: String
    ): YearMonth = receiver.parse(input, receiver.Format { byUnicodePattern(unicodePattern) })

    override fun parseOrNull(
        receiver: YearMonth.Companion,
        input: String,
        unicodePattern: String
    ): YearMonth? =
        receiver.parseOrNull(input, receiver.Format { byUnicodePattern(unicodePattern) })

    override fun year(receiver: YearMonth): Int = receiver.year

    override fun month(receiver: YearMonth): Month = receiver.month

    override fun firstDay(receiver: YearMonth): LocalDate = receiver.firstDay

    override fun lastDay(receiver: YearMonth): LocalDate = receiver.lastDay

    override fun numberOfDays(receiver: YearMonth): Int = receiver.numberOfDays

    override fun format(receiver: YearMonth, unicodePattern: String): String =
        receiver.format(YearMonth.Format { byUnicodePattern(unicodePattern) })

    override fun onDay(receiver: YearMonth, day: Int): LocalDate = receiver.onDay(day)

    override fun yearsUntil(receiver: YearMonth, other: YearMonth): Int = receiver.yearsUntil(other)

    override fun monthsUntil(receiver: YearMonth, other: YearMonth): Int =
        receiver.monthsUntil(other)

    override fun until(receiver: YearMonth, other: YearMonth, unit: DateTimeUnit.MonthBased): Long =
        receiver.until(other, unit)

    override fun plusYear(receiver: YearMonth): YearMonth = receiver.plusYear()

    override fun minusYear(receiver: YearMonth): YearMonth = receiver.minusYear()

    override fun plusMonth(receiver: YearMonth): YearMonth = receiver.plusMonth()

    override fun minusMonth(receiver: YearMonth): YearMonth = receiver.minusMonth()

    override fun plus(receiver: YearMonth, value: Int, unit: DateTimeUnit.MonthBased): YearMonth =
        receiver.plus(value, unit)

    override fun minus(receiver: YearMonth, value: Int, unit: DateTimeUnit.MonthBased): YearMonth =
        receiver.minus(value, unit)

    override fun plus(receiver: YearMonth, value: Long, unit: DateTimeUnit.MonthBased): YearMonth =
        receiver.plus(value, unit)

    override fun minus(receiver: YearMonth, value: Long, unit: DateTimeUnit.MonthBased): YearMonth =
        receiver.minus(value, unit)

    ///////////////////////////////////////////////////////////////////////////
    // LocalIsoWeekDate
    ///////////////////////////////////////////////////////////////////////////

    override fun LocalIsoWeekDate(
        isoWeekYear: Int,
        isoWeekNumber: Int,
        dayOfWeek: DayOfWeek
    ): LocalIsoWeekDate = kotlinx.datetime.LocalIsoWeekDate(isoWeekYear, isoWeekNumber, dayOfWeek)

    override fun LocalIsoWeekDate(
        isoWeekYear: Int,
        isoWeekNumber: Int,
        dayOfWeek: Int
    ): LocalIsoWeekDate = kotlinx.datetime.LocalIsoWeekDate(isoWeekYear, isoWeekNumber, dayOfWeek)

    override fun orNull(
        receiver: LocalIsoWeekDate.Companion,
        isoWeekYear: Int,
        isoWeekNumber: Int,
        dayOfWeek: DayOfWeek
    ): LocalIsoWeekDate? = receiver.orNull(isoWeekYear, isoWeekNumber, dayOfWeek)

    override fun orNull(
        receiver: LocalIsoWeekDate.Companion,
        isoWeekYear: Int,
        isoWeekNumber: Int,
        dayOfWeek: Int
    ): LocalIsoWeekDate? = receiver.orNull(isoWeekYear, isoWeekNumber, dayOfWeek)

    override fun parse(receiver: LocalIsoWeekDate.Companion, isoString: String): LocalIsoWeekDate =
        receiver.parse(isoString)

    override fun parseOrNull(
        receiver: LocalIsoWeekDate.Companion,
        isoString: String
    ): LocalIsoWeekDate? = receiver.parseOrNull(isoString)

    override fun isoWeekYear(receiver: LocalIsoWeekDate): Int = receiver.isoWeekYear

    override fun isoWeekNumber(receiver: LocalIsoWeekDate): Int = receiver.isoWeekNumber

    override fun dayOfWeek(receiver: LocalIsoWeekDate): DayOfWeek = receiver.dayOfWeek

    override fun toLocalDate(receiver: LocalIsoWeekDate): LocalDate = receiver.toLocalDate()

    ///////////////////////////////////////////////////////////////////////////
    // Month and DayOfWeek
    ///////////////////////////////////////////////////////////////////////////

    override fun Month(number: Int): Month = kotlinx.datetime.Month(number)

    override fun number(receiver: Month): Int = receiver.number

    override fun DayOfWeek(isoDayNumber: Int): DayOfWeek = kotlinx.datetime.DayOfWeek(isoDayNumber)

    override fun isoDayNumber(receiver: DayOfWeek): Int = receiver.isoDayNumber

    ///////////////////////////////////////////////////////////////////////////
    // UtcOffset
    ///////////////////////////////////////////////////////////////////////////

    override fun UtcOffset(hours: Int?, minutes: Int?, seconds: Int?): UtcOffset =
        kotlinx.datetime.UtcOffset(hours, minutes, seconds)

    override fun orNull(
        receiver: UtcOffset.Companion,
        hours: Int?,
        minutes: Int?,
        seconds: Int?
    ): UtcOffset? = receiver.orNull(hours, minutes, seconds)

    override fun parse(receiver: UtcOffset.Companion, input: String): UtcOffset =
        receiver.parse(input)

    override fun parseOrNull(receiver: UtcOffset.Companion, input: String): UtcOffset? =
        receiver.parseOrNull(input)

    override fun totalSeconds(receiver: UtcOffset): Int = receiver.totalSeconds

    override fun asTimeZone(receiver: UtcOffset): FixedOffsetTimeZone = receiver.asTimeZone()

    ///////////////////////////////////////////////////////////////////////////
    // TimeZone
    ///////////////////////////////////////////////////////////////////////////

    override fun get(receiver: TimeZoneContext.System, id: String): TimeZone = receiver.get(id)

    override fun getOrNull(receiver: TimeZoneContext.System, id: String): TimeZone? =
        receiver.getOrNull(id)

    override fun availableZoneIds(receiver: TimeZoneContext.System): Set<String> =
        receiver.availableZoneIds()

    override fun currentTimeZoneId(receiver: TimeZoneContext.System): String =
        receiver.currentTimeZoneId()

    override fun currentTimeZone(receiver: TimeZoneContext.System): TimeZone =
        receiver.currentTimeZone()

    override fun FixedOffsetTimeZone(offset: UtcOffset): FixedOffsetTimeZone =
        kotlinx.datetime.FixedOffsetTimeZone(offset)

    override fun id(receiver: TimeZone): String = receiver.id

    override fun offsetAt(receiver: TimeZone, instant: Instant): UtcOffset =
        receiver.offsetAt(instant)

    override fun standardOffsetAt(receiver: TimeZone, instant: Instant): UtcOffset =
        receiver.standardOffsetAt(instant)

    override fun offset(receiver: FixedOffsetTimeZone): UtcOffset = receiver.offset

    ///////////////////////////////////////////////////////////////////////////
    // Instant
    ///////////////////////////////////////////////////////////////////////////

    override fun toLocalDateTime(receiver: Instant, timeZone: TimeZone): LocalDateTime =
        receiver.toLocalDateTime(timeZone)

    override fun offsetIn(receiver: Instant, timeZone: TimeZone): UtcOffset =
        receiver.offsetIn(timeZone)

    override fun plus(
        receiver: Instant,
        period: DateTimePeriod,
        timeZone: TimeZone,
        onTransition: TransitionHandler
    ): Instant = receiver.plus(period, timeZone, onTransition)

    override fun minus(
        receiver: Instant,
        period: DateTimePeriod,
        timeZone: TimeZone,
        onTransition: TransitionHandler
    ): Instant = receiver.minus(period, timeZone, onTransition)

    override fun periodUntil(
        receiver: Instant,
        other: Instant,
        timeZone: TimeZone,
        onTransition: TransitionHandler
    ): DateTimePeriod = receiver.periodUntil(other, timeZone, onTransition)

    override fun periodFrom(
        receiver: Instant,
        other: Instant,
        timeZone: TimeZone,
        onTransition: TransitionHandler
    ): DateTimePeriod = receiver.periodFrom(other, timeZone, onTransition)

    override fun until(
        receiver: Instant,
        other: Instant,
        unit: DateTimeUnit,
        timeZone: TimeZone,
        onTransition: TransitionHandler
    ): Long = receiver.until(other, unit, timeZone, onTransition)

    override fun until(receiver: Instant, other: Instant, unit: DateTimeUnit.TimeBased): Long =
        receiver.until(other, unit)

    override fun daysUntil(
        receiver: Instant,
        other: Instant,
        timeZone: TimeZone,
        onTransition: TransitionHandler
    ): Int = receiver.daysUntil(other, timeZone, onTransition)

    override fun monthsUntil(
        receiver: Instant,
        other: Instant,
        timeZone: TimeZone,
        onTransition: TransitionHandler
    ): Int = receiver.monthsUntil(other, timeZone, onTransition)

    override fun yearsUntil(
        receiver: Instant,
        other: Instant,
        timeZone: TimeZone,
        onTransition: TransitionHandler
    ): Int = receiver.yearsUntil(other, timeZone, onTransition)

    override fun plus(
        receiver: Instant,
        value: Int,
        unit: DateTimeUnit,
        timeZone: TimeZone,
        onTransition: TransitionHandler
    ): Instant = receiver.plus(value, unit, timeZone, onTransition)

    override fun minus(
        receiver: Instant,
        value: Int,
        unit: DateTimeUnit,
        timeZone: TimeZone,
        onTransition: TransitionHandler
    ): Instant = receiver.minus(value, unit, timeZone, onTransition)

    override fun plus(receiver: Instant, value: Int, unit: DateTimeUnit.TimeBased): Instant =
        receiver.plus(value, unit)

    override fun minus(receiver: Instant, value: Int, unit: DateTimeUnit.TimeBased): Instant =
        receiver.minus(value, unit)

    override fun plus(
        receiver: Instant,
        value: Long,
        unit: DateTimeUnit,
        timeZone: TimeZone,
        onTransition: TransitionHandler
    ): Instant = receiver.plus(value, unit, timeZone, onTransition)

    override fun minus(
        receiver: Instant,
        value: Long,
        unit: DateTimeUnit,
        timeZone: TimeZone,
        onTransition: TransitionHandler
    ): Instant = receiver.minus(value, unit, timeZone, onTransition)

    override fun plus(receiver: Instant, value: Long, unit: DateTimeUnit.TimeBased): Instant =
        receiver.plus(value, unit)

    override fun minus(receiver: Instant, value: Long, unit: DateTimeUnit.TimeBased): Instant =
        receiver.minus(value, unit)

    override fun minus(
        receiver: Instant,
        other: Instant,
        unit: DateTimeUnit,
        timeZone: TimeZone,
        onTransition: TransitionHandler
    ): Long = receiver.minus(other, unit, timeZone, onTransition)

    override fun minus(receiver: Instant, other: Instant, unit: DateTimeUnit.TimeBased): Long =
        receiver.minus(other, unit)

    ///////////////////////////////////////////////////////////////////////////
    // Clock
    ///////////////////////////////////////////////////////////////////////////

    override fun todayIn(receiver: Clock.System, timeZone: TimeZone): LocalDate =
        receiver.todayIn(timeZone)

    ///////////////////////////////////////////////////////////////////////////
    // DateTimePeriod
    ///////////////////////////////////////////////////////////////////////////

    override fun DateTimePeriod(
        years: Int,
        months: Int,
        days: Int,
        hours: Int,
        minutes: Int,
        seconds: Int,
        nanoseconds: Long
    ): DateTimePeriod = kotlinx.datetime.DateTimePeriod(
        years = years,
        months = months,
        days = days,
        hours = hours,
        minutes = minutes,
        seconds = seconds,
        nanoseconds = nanoseconds
    )

    override fun DatePeriod(years: Int, months: Int, days: Int): DatePeriod =
        kotlinx.datetime.DatePeriod(years, months, days)

    override fun parse(receiver: DateTimePeriod.Companion, text: String): DateTimePeriod =
        receiver.parse(text)

    override fun parseOrNull(receiver: DateTimePeriod.Companion, text: String): DateTimePeriod? =
        receiver.parseOrNull(text)

    override fun parse(receiver: DatePeriod.Companion, text: String): DatePeriod =
        receiver.parse(text)

    override fun parseOrNull(receiver: DatePeriod.Companion, text: String): DatePeriod? =
        receiver.parseOrNull(text)

    override fun years(receiver: DateTimePeriod): Int = receiver.years

    override fun months(receiver: DateTimePeriod): Int = receiver.months

    override fun days(receiver: DateTimePeriod): Int = receiver.days

    override fun hours(receiver: DateTimePeriod): Int = receiver.hours

    override fun minutes(receiver: DateTimePeriod): Int = receiver.minutes

    override fun seconds(receiver: DateTimePeriod): Int = receiver.seconds

    override fun nanoseconds(receiver: DateTimePeriod): Int = receiver.nanoseconds

    override fun toDateTimePeriod(receiver: Duration): DateTimePeriod = receiver.toDateTimePeriod()

    ///////////////////////////////////////////////////////////////////////////
    // DateTimeUnit
    ///////////////////////////////////////////////////////////////////////////

    override fun times(receiver: DateTimeUnit, scalar: Int): DateTimeUnit = receiver * scalar

    override fun times(receiver: DateTimeUnit.TimeBased, scalar: Int): DateTimeUnit.TimeBased =
        receiver * scalar

    override fun times(receiver: DateTimeUnit.DayBased, scalar: Int): DateTimeUnit.DayBased =
        receiver * scalar

    override fun times(receiver: DateTimeUnit.MonthBased, scalar: Int): DateTimeUnit.MonthBased =
        receiver * scalar

    override fun nanoseconds(receiver: DateTimeUnit.TimeBased): Long = receiver.nanoseconds

    override fun duration(receiver: DateTimeUnit.TimeBased): Duration = receiver.duration

    override fun days(receiver: DateTimeUnit.DayBased): Int = receiver.days

    override fun months(receiver: DateTimeUnit.MonthBased): Int = receiver.months
}
