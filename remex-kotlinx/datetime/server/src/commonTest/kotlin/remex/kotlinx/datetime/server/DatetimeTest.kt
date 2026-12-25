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
@file:OptIn(FormatStringsInDatetimeFormats::class)

package remex.kotlinx.datetime.server

import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DateTimeArithmeticException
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
import kotlinx.datetime.until
import kotlinx.datetime.yearMonth
import kotlinx.datetime.yearsUntil
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.dsl.Literal
import remex.client.invocable.invoke
import remex.client.stdlib.dsl.FromEpochSeconds
import remex.client.stdlib.dsl.Literal
import remex.kotlinx.datetime.client.dsl.AsTimeZone
import remex.kotlinx.datetime.client.dsl.AtDate
import remex.kotlinx.datetime.client.dsl.AtStartOfDayIn
import remex.kotlinx.datetime.client.dsl.AtTime
import remex.kotlinx.datetime.client.dsl.AvailableZoneIds
import remex.kotlinx.datetime.client.dsl.CurrentTimeZone
import remex.kotlinx.datetime.client.dsl.CurrentTimeZoneId
import remex.kotlinx.datetime.client.dsl.Date
import remex.kotlinx.datetime.client.dsl.DatePeriod
import remex.kotlinx.datetime.client.dsl.DateTimePeriod
import remex.kotlinx.datetime.client.dsl.Day
import remex.kotlinx.datetime.client.dsl.DayOfWeek
import remex.kotlinx.datetime.client.dsl.DayOfYear
import remex.kotlinx.datetime.client.dsl.Days
import remex.kotlinx.datetime.client.dsl.DaysUntil
import remex.kotlinx.datetime.client.dsl.Duration
import remex.kotlinx.datetime.client.dsl.FirstDay
import remex.kotlinx.datetime.client.dsl.FixedOffsetTimeZone
import remex.kotlinx.datetime.client.dsl.Format
import remex.kotlinx.datetime.client.dsl.FromEpochDays
import remex.kotlinx.datetime.client.dsl.FromMillisecondOfDay
import remex.kotlinx.datetime.client.dsl.FromNanosecondOfDay
import remex.kotlinx.datetime.client.dsl.FromSecondOfDay
import remex.kotlinx.datetime.client.dsl.Get
import remex.kotlinx.datetime.client.dsl.GetOrNull
import remex.kotlinx.datetime.client.dsl.Hour
import remex.kotlinx.datetime.client.dsl.Hours
import remex.kotlinx.datetime.client.dsl.Id
import remex.kotlinx.datetime.client.dsl.IsoDayNumber
import remex.kotlinx.datetime.client.dsl.IsoWeekNumber
import remex.kotlinx.datetime.client.dsl.IsoWeekYear
import remex.kotlinx.datetime.client.dsl.LastDay
import remex.kotlinx.datetime.client.dsl.Literal
import remex.kotlinx.datetime.client.dsl.LocalDate
import remex.kotlinx.datetime.client.dsl.LocalDateTime
import remex.kotlinx.datetime.client.dsl.LocalIsoWeekDate
import remex.kotlinx.datetime.client.dsl.LocalTime
import remex.kotlinx.datetime.client.dsl.Minus
import remex.kotlinx.datetime.client.dsl.MinusMonth
import remex.kotlinx.datetime.client.dsl.MinusYear
import remex.kotlinx.datetime.client.dsl.Minute
import remex.kotlinx.datetime.client.dsl.Minutes
import remex.kotlinx.datetime.client.dsl.Month
import remex.kotlinx.datetime.client.dsl.Months
import remex.kotlinx.datetime.client.dsl.MonthsUntil
import remex.kotlinx.datetime.client.dsl.Nanosecond
import remex.kotlinx.datetime.client.dsl.Nanoseconds
import remex.kotlinx.datetime.client.dsl.Next
import remex.kotlinx.datetime.client.dsl.NextOrSame
import remex.kotlinx.datetime.client.dsl.Number
import remex.kotlinx.datetime.client.dsl.NumberOfDays
import remex.kotlinx.datetime.client.dsl.Offset
import remex.kotlinx.datetime.client.dsl.OffsetAt
import remex.kotlinx.datetime.client.dsl.OffsetIn
import remex.kotlinx.datetime.client.dsl.OnDay
import remex.kotlinx.datetime.client.dsl.OrNull
import remex.kotlinx.datetime.client.dsl.Parse
import remex.kotlinx.datetime.client.dsl.ParseOrNull
import remex.kotlinx.datetime.client.dsl.PeriodFrom
import remex.kotlinx.datetime.client.dsl.PeriodUntil
import remex.kotlinx.datetime.client.dsl.Plus
import remex.kotlinx.datetime.client.dsl.PlusMonth
import remex.kotlinx.datetime.client.dsl.PlusYear
import remex.kotlinx.datetime.client.dsl.Previous
import remex.kotlinx.datetime.client.dsl.PreviousOrSame
import remex.kotlinx.datetime.client.dsl.Second
import remex.kotlinx.datetime.client.dsl.Seconds
import remex.kotlinx.datetime.client.dsl.StandardOffsetAt
import remex.kotlinx.datetime.client.dsl.Time
import remex.kotlinx.datetime.client.dsl.ToDateTimePeriod
import remex.kotlinx.datetime.client.dsl.ToEpochDays
import remex.kotlinx.datetime.client.dsl.ToInstant
import remex.kotlinx.datetime.client.dsl.ToLocalDate
import remex.kotlinx.datetime.client.dsl.ToLocalDateTime
import remex.kotlinx.datetime.client.dsl.ToLocalIsoWeekDate
import remex.kotlinx.datetime.client.dsl.ToMillisecondOfDay
import remex.kotlinx.datetime.client.dsl.ToNanosecondOfDay
import remex.kotlinx.datetime.client.dsl.ToSecondOfDay
import remex.kotlinx.datetime.client.dsl.TodayIn
import remex.kotlinx.datetime.client.dsl.TotalSeconds
import remex.kotlinx.datetime.client.dsl.Until
import remex.kotlinx.datetime.client.dsl.UtcOffset
import remex.kotlinx.datetime.client.dsl.Year
import remex.kotlinx.datetime.client.dsl.YearMonth
import remex.kotlinx.datetime.client.dsl.Years
import remex.kotlinx.datetime.client.dsl.YearsUntil
import remex.kotlinx.datetime.client.dsl.minus
import remex.kotlinx.datetime.client.dsl.plus
import remex.kotlinx.datetime.client.dsl.times
import remex.kotlinx.datetime.server.dsl.NextDay
import remex.server.RemexServer
import remex.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import remex.kotlinx.datetime.client.dsl.DateTimeArithmeticException as DateTimeArithmeticFault

class DatetimeTest {

    private val paris = UtcOffset(hours = 2).asTimeZone()

    ///////////////////////////////////////////////////////////////////////////
    // Values
    ///////////////////////////////////////////////////////////////////////////

    // Every type crosses both ways through a service that lists the datetime service in its
    // dependencies, a subtype as itself, and a null as null.
    @Test
    fun values() = datetime { client ->
        val moment = Moment(
            date = LocalDate(2024, 2, 29),
            time = LocalTime(23, 59, 59, 999_999_999),
            dateTime = LocalDateTime(-12, 3, 4, 5, 6, 7, 8),
            yearMonth = YearMonth(-1, 12),
            week = LocalIsoWeekDate(2026, 53, DayOfWeek.FRIDAY),
            offset = UtcOffset(hours = -5, minutes = -30),
            zone = TimeZone.UTC,
            fixedZone = paris,
            period = DateTimePeriod(years = 1, months = -2, days = 3, hours = 4, nanoseconds = 5),
            datePeriod = DatePeriod(years = -1, months = 2, days = 30),
            unit = DateTimeUnit.MILLISECOND * 5,
            dayUnit = DateTimeUnit.WEEK,
            month = Month.FEBRUARY,
            day = DayOfWeek.SUNDAY,
            handler = TransitionHandler.REJECT_TRANSITIONS,
            missing = null
        )

        val echoed = client.echo(moment)

        assertEquals(moment.date, echoed.date)
        assertEquals(moment.time, echoed.time)
        assertEquals(moment.dateTime, echoed.dateTime)
        assertEquals(moment.yearMonth, echoed.yearMonth)
        assertEquals(moment.week, echoed.week)
        assertEquals(moment.offset, echoed.offset)
        assertEquals(moment.zone, echoed.zone)
        assertEquals(moment.fixedZone, echoed.fixedZone)
        assertEquals(moment.period, echoed.period)
        assertEquals(moment.datePeriod, echoed.datePeriod)
        assertEquals(moment.unit, echoed.unit)
        assertEquals(moment.dayUnit, echoed.dayUnit)
        assertEquals(moment.month, echoed.month)
        assertEquals(moment.day, echoed.day)
        assertSame(moment.handler, echoed.handler)
        assertNull(echoed.missing)

        assertEquals(LocalDate(2025, 1, 1), client.nextDay(LocalDate(2024, 12, 31)))
    }

    // A program calls the function of a service with a value that it built with the datetime
    // service, and reads what it returns.
    @Test
    fun betweenServices() = datetime { client ->
        val next by client.programs.creating(Long.adapter, String.adapter) { days ->
            NextDay(LocalDate.FromEpochDays(days)).DayOfWeek.ToString()
        }

        val date = LocalDate(2024, 12, 31)
        assertEquals(date.plus(1, DateTimeUnit.DAY).dayOfWeek.toString(), next(date.toEpochDays()))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Dates
    ///////////////////////////////////////////////////////////////////////////

    @Test
    fun localDates() = datetime { client ->
        val computed by client.programs.creating(Long.adapter, Results) { days ->
            val date by LocalDate.FromEpochDays(days)
            val other by LocalDate(Literal(2024), Literal(2), Literal(29))
            val week by Literal(DateTimeUnit.WEEK)
            val monday by Literal(DayOfWeek.MONDAY)

            Results(
                ListOf(
                    date.ToString(), date.Year.ToString(), date.Month.ToString(),
                    date.Day.ToString(), date.DayOfWeek.ToString(), date.DayOfYear.ToString(),
                    date.ToEpochDays().ToString(), date.YearMonth.ToString(),
                    date.ToLocalIsoWeekDate().ToString(),
                    (date + Literal(DatePeriod(months = 1, days = 3))).ToString(),
                    (date - Literal(DatePeriod(years = 1))).ToString(),
                    (date - other).ToString(),
                    date.PeriodUntil(other).ToString(), date.PeriodFrom(other).ToString(),
                    date.Until(other, week).ToString(), date.DaysUntil(other).ToString(),
                    date.MonthsUntil(other).ToString(), date.YearsUntil(other).ToString(),
                    date.Plus(Literal(2), week).ToString(),
                    date.Minus(Literal(2), week).ToString(),
                    date.Plus(Literal(3L), week).ToString(),
                    date.Minus(Literal(3L), week).ToString(),
                    date.PreviousOrSame(monday).ToString(), date.NextOrSame(monday).ToString(),
                    date.Previous(monday).ToString(), date.Next(monday).ToString(),
                    date.AtTime(Literal(10), Literal(15)).ToString(),
                    date.AtTime(Literal(10), Literal(15), Literal(30), Literal(5)).ToString(),
                    date.AtTime(Literal(LocalTime(1, 2))).ToString(),
                    date.AtStartOfDayIn(Literal(TimeZone.UTC)).ToString(),
                    date.Format(Literal("dd/MM/yyyy")),
                    LocalDate(Literal(2024), Literal(Month.MARCH), Literal(1)).ToString(),
                    LocalDate.OrNull(Literal(2023), Literal(2), Literal(29)).ToString(),
                    LocalDate.OrNull(Literal(2024), Literal(Month.FEBRUARY), Literal(29))
                        .ToString(),
                    LocalDate.Parse(Literal("2026-12-22")).ToString(),
                    LocalDate.ParseOrNull(Literal("22/12/2026")).ToString(),
                    LocalDate.Parse(Literal("22/12/2026"), Literal("dd/MM/yyyy")).ToString(),
                    LocalDate.ParseOrNull(Literal("2026"), Literal("dd/MM/yyyy")).ToString(),
                    LocalDate.FromEpochDays(Literal(20_000)).ToString()
                )
            )
        }

        listOf(
            LocalDate(2026, 12, 22),
            LocalDate(1969, 7, 20),
            LocalDate(2024, 2, 29)
        ).forEach { date ->
            val other = LocalDate(2024, 2, 29)
            val week = DateTimeUnit.WEEK
            val monday = DayOfWeek.MONDAY
            val pattern = LocalDate.Format { byUnicodePattern("dd/MM/yyyy") }

            val expected = listOf(
                date.toString(), date.year, date.month, date.day, date.dayOfWeek, date.dayOfYear,
                date.toEpochDays(), date.yearMonth, date.toLocalIsoWeekDate(),
                date + DatePeriod(months = 1, days = 3), date - DatePeriod(years = 1),
                date - other, date.periodUntil(other), date.periodFrom(other),
                date.until(other, week), date.daysUntil(other), date.monthsUntil(other),
                date.yearsUntil(other), date.plus(2, week), date.minus(2, week),
                date.plus(3L, week), date.minus(3L, week), date.previousOrSame(monday),
                date.nextOrSame(monday), date.previous(monday), date.next(monday),
                date.atTime(10, 15), date.atTime(10, 15, 30, 5), date.atTime(LocalTime(1, 2)),
                date.atStartOfDayIn(TimeZone.UTC), date.format(pattern),
                LocalDate(2024, Month.MARCH, 1), LocalDate.orNull(2023, 2, 29),
                LocalDate.orNull(2024, Month.FEBRUARY, 29), LocalDate.parse("2026-12-22"),
                LocalDate.parseOrNull("22/12/2026"), LocalDate.parse("22/12/2026", pattern),
                LocalDate.parseOrNull("2026", pattern), LocalDate.fromEpochDays(20_000)
            )

            assertEquals(
                expected.map { it.toString() },
                computed(date.toEpochDays()).values
            )
        }
    }

    @Test
    fun yearMonthsAndWeeks() = datetime { client ->
        val computed by client.programs.creating(Int.adapter, Results) { year ->
            val month by YearMonth(year, Literal(2))
            val other by Literal(YearMonth(2030, 7))
            val quarter by Literal(DateTimeUnit.QUARTER)
            val week by LocalIsoWeekDate(year, Literal(9), Literal(DayOfWeek.THURSDAY))

            Results(
                ListOf(
                    month.ToString(), month.Year.ToString(), month.Month.ToString(),
                    month.FirstDay.ToString(), month.LastDay.ToString(),
                    month.NumberOfDays.ToString(), month.OnDay(Literal(14)).ToString(),
                    month.YearsUntil(other).ToString(), month.MonthsUntil(other).ToString(),
                    month.Until(other, quarter).ToString(),
                    month.PlusYear().ToString(), month.MinusYear().ToString(),
                    month.PlusMonth().ToString(), month.MinusMonth().ToString(),
                    month.Plus(Literal(2), quarter).ToString(),
                    month.Minus(Literal(2), quarter).ToString(),
                    month.Plus(Literal(5L), quarter).ToString(),
                    month.Minus(Literal(5L), quarter).ToString(),
                    month.Format(Literal("MM/yyyy")),
                    YearMonth(year, Literal(Month.MAY)).ToString(),
                    YearMonth.OrNull(year, Literal(13)).ToString(),
                    YearMonth.OrNull(year, Literal(Month.JUNE)).ToString(),
                    YearMonth.Parse(Literal("2026-12")).ToString(),
                    YearMonth.ParseOrNull(Literal("12/2026")).ToString(),
                    YearMonth.Parse(Literal("12/2026"), Literal("MM/yyyy")).ToString(),
                    YearMonth.ParseOrNull(Literal("2026"), Literal("MM/yyyy")).ToString(),
                    week.ToString(), week.IsoWeekYear.ToString(), week.IsoWeekNumber.ToString(),
                    week.DayOfWeek.ToString(), week.ToLocalDate().ToString(),
                    LocalIsoWeekDate(year, Literal(1), Literal(7)).ToString(),
                    LocalIsoWeekDate.OrNull(year, Literal(60), Literal(DayOfWeek.MONDAY))
                        .ToString(),
                    LocalIsoWeekDate.OrNull(year, Literal(2), Literal(3)).ToString(),
                    LocalIsoWeekDate.Parse(Literal("2026-W52-2")).ToString(),
                    LocalIsoWeekDate.ParseOrNull(Literal("2026-52")).ToString(),
                    Month(Literal(11)).ToString(), Literal(Month.APRIL).Number.ToString(),
                    DayOfWeek(Literal(6)).ToString(),
                    Literal(DayOfWeek.TUESDAY).IsoDayNumber.ToString()
                )
            )
        }

        listOf(2024, 1999).forEach { year ->
            val month = YearMonth(year, 2)
            val other = YearMonth(2030, 7)
            val quarter = DateTimeUnit.QUARTER
            val week = LocalIsoWeekDate(year, 9, DayOfWeek.THURSDAY)
            val pattern = YearMonth.Format { byUnicodePattern("MM/yyyy") }

            val expected = listOf(
                month, month.year, month.month, month.firstDay, month.lastDay,
                month.numberOfDays, month.onDay(14), month.yearsUntil(other),
                month.monthsUntil(other), month.until(other, quarter), month.plusYear(),
                month.minusYear(), month.plusMonth(), month.minusMonth(),
                month.plus(2, quarter), month.minus(2, quarter), month.plus(5L, quarter),
                month.minus(5L, quarter), month.format(pattern), YearMonth(year, Month.MAY),
                YearMonth.orNull(year, 13), YearMonth.orNull(year, Month.JUNE),
                YearMonth.parse("2026-12"), YearMonth.parseOrNull("12/2026"),
                YearMonth.parse("12/2026", pattern), YearMonth.parseOrNull("2026", pattern),
                week, week.isoWeekYear, week.isoWeekNumber, week.dayOfWeek, week.toLocalDate(),
                LocalIsoWeekDate(year, 1, 7),
                LocalIsoWeekDate.orNull(year, 60, DayOfWeek.MONDAY),
                LocalIsoWeekDate.orNull(year, 2, 3), LocalIsoWeekDate.parse("2026-W52-2"),
                LocalIsoWeekDate.parseOrNull("2026-52"), Month(11), Month.APRIL.number,
                DayOfWeek(6), DayOfWeek.TUESDAY.isoDayNumber
            )

            assertEquals(expected.map { it.toString() }, computed(year).values)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Times
    ///////////////////////////////////////////////////////////////////////////

    @Test
    fun localTimesAndDateTimes() = datetime { client ->
        val computed by client.programs.creating(Long.adapter, Results) { nanoseconds ->
            val time by LocalTime.FromNanosecondOfDay(nanoseconds)
            val date by Literal(LocalDate(2026, 12, 22))
            val moment by LocalDateTime(date, time)
            val reject by Literal(TransitionHandler.REJECT_TRANSITIONS)
            val zone by Literal(TimeZone.UTC)

            Results(
                ListOf(
                    time.ToString(), time.Hour.ToString(), time.Minute.ToString(),
                    time.Second.ToString(), time.Nanosecond.ToString(),
                    time.ToSecondOfDay().ToString(), time.ToMillisecondOfDay().ToString(),
                    time.ToNanosecondOfDay().ToString(), time.Format(Literal("HH:mm")),
                    time.AtDate(Literal(2026), Literal(12), Literal(22)).ToString(),
                    time.AtDate(Literal(2026), Literal(Month.JULY), Literal(4)).ToString(),
                    time.AtDate(date).ToString(),
                    LocalTime(Literal(7), Literal(8)).ToString(),
                    LocalTime(Literal(7), Literal(8), Literal(9), Literal(10)).ToString(),
                    LocalTime.OrNull(Literal(24), Literal(0)).ToString(),
                    LocalTime.OrNull(Literal(1), Literal(2), Literal(3), Literal(4)).ToString(),
                    LocalTime.Parse(Literal("10:15:30")).ToString(),
                    LocalTime.ParseOrNull(Literal("10h15")).ToString(),
                    LocalTime.Parse(Literal("10-15"), Literal("HH-mm")).ToString(),
                    LocalTime.ParseOrNull(Literal("10"), Literal("HH-mm")).ToString(),
                    LocalTime.FromSecondOfDay(Literal(3_661)).ToString(),
                    LocalTime.FromMillisecondOfDay(Literal(3_661_001)).ToString(),
                    moment.ToString(), moment.Year.ToString(), moment.Month.ToString(),
                    moment.Day.ToString(), moment.DayOfWeek.ToString(),
                    moment.DayOfYear.ToString(), moment.Hour.ToString(),
                    moment.Minute.ToString(), moment.Second.ToString(),
                    moment.Nanosecond.ToString(), moment.Date.ToString(),
                    moment.Time.ToString(), moment.Format(Literal("dd/MM/yyyy HH:mm")),
                    moment.ToInstant(zone, reject).ToString(),
                    moment.ToInstant(zone, reject, Literal(UtcOffset.ZERO)).ToString(),
                    moment.ToInstant(Literal(TimeZone.UTC)).ToString(),
                    moment.ToInstant(Literal(UtcOffset(hours = 3))).ToString(),
                    LocalDateTime(
                        Literal(2020), Literal(1), Literal(2), Literal(3), Literal(4)
                    ).ToString(),
                    LocalDateTime(
                        Literal(2020), Literal(Month.MAY), Literal(2), Literal(3), Literal(4),
                        Literal(5), Literal(6)
                    ).ToString(),
                    LocalDateTime.OrNull(
                        Literal(2020), Literal(2), Literal(30), Literal(3), Literal(4)
                    ).ToString(),
                    LocalDateTime.OrNull(
                        Literal(2020), Literal(Month.MAY), Literal(2), Literal(3), Literal(4)
                    ).ToString(),
                    LocalDateTime.Parse(Literal("2026-12-22T10:15:30")).ToString(),
                    LocalDateTime.ParseOrNull(Literal("2026-12-22")).ToString(),
                    LocalDateTime.Parse(Literal("22/12/2026 10:15"), Literal("dd/MM/yyyy HH:mm"))
                        .ToString(),
                    LocalDateTime.ParseOrNull(Literal("22/12"), Literal("dd/MM/yyyy HH:mm"))
                        .ToString()
                )
            )
        }

        listOf(
            LocalTime(10, 15, 30, 123),
            LocalTime(0, 0),
            LocalTime(23, 59, 59)
        ).forEach { time ->
            val date = LocalDate(2026, 12, 22)
            val moment = LocalDateTime(date, time)
            val reject = TransitionHandler.REJECT_TRANSITIONS
            val zone = TimeZone.UTC
            val timePattern = LocalTime.Format { byUnicodePattern("HH-mm") }
            val momentPattern = LocalDateTime.Format { byUnicodePattern("dd/MM/yyyy HH:mm") }

            val expected = listOf(
                time, time.hour, time.minute, time.second, time.nanosecond, time.toSecondOfDay(),
                time.toMillisecondOfDay(), time.toNanosecondOfDay(),
                time.format(LocalTime.Format { byUnicodePattern("HH:mm") }),
                time.atDate(2026, 12, 22), time.atDate(2026, Month.JULY, 4), time.atDate(date),
                LocalTime(7, 8), LocalTime(7, 8, 9, 10), LocalTime.orNull(24, 0),
                LocalTime.orNull(1, 2, 3, 4), LocalTime.parse("10:15:30"),
                LocalTime.parseOrNull("10h15"), LocalTime.parse("10-15", timePattern),
                LocalTime.parseOrNull("10", timePattern), LocalTime.fromSecondOfDay(3_661),
                LocalTime.fromMillisecondOfDay(3_661_001), moment, moment.year, moment.month,
                moment.day, moment.dayOfWeek, moment.dayOfYear, moment.hour, moment.minute,
                moment.second, moment.nanosecond, moment.date, moment.time,
                moment.format(momentPattern), moment.toInstant(zone, reject),
                moment.toInstant(zone, reject, UtcOffset.ZERO), moment.toInstant(TimeZone.UTC),
                moment.toInstant(UtcOffset(hours = 3)), LocalDateTime(2020, 1, 2, 3, 4),
                LocalDateTime(2020, Month.MAY, 2, 3, 4, 5, 6),
                LocalDateTime.orNull(2020, 2, 30, 3, 4),
                LocalDateTime.orNull(2020, Month.MAY, 2, 3, 4),
                LocalDateTime.parse("2026-12-22T10:15:30"),
                LocalDateTime.parseOrNull("2026-12-22"),
                LocalDateTime.parse("22/12/2026 10:15", momentPattern),
                LocalDateTime.parseOrNull("22/12", momentPattern)
            )

            assertEquals(
                expected.map { it.toString() },
                computed(time.toNanosecondOfDay()).values
            )
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Offsets, time zones and instants
    ///////////////////////////////////////////////////////////////////////////

    @Test
    fun offsetsAndZones() = datetime { client ->
        val computed by client.programs.creating(Int.adapter, Results) { hours ->
            val offset by UtcOffset(hours)
            val zone by offset.AsTimeZone()
            val instant by Instant.FromEpochSeconds(Literal(1_700_000_000L), Literal(0))

            Results(
                ListOf(
                    offset.ToString(), offset.TotalSeconds.ToString(), zone.ToString(),
                    zone.Id, zone.Offset.ToString(), zone.OffsetAt(instant).ToString(),
                    zone.StandardOffsetAt(instant).ToString(),
                    UtcOffset(hours, Literal(30)).ToString(),
                    UtcOffset(Null(Int), Null(Int), Literal(3_661)).ToString(),
                    UtcOffset.OrNull(Literal(19)).ToString(),
                    UtcOffset.OrNull(hours, Literal(15), Literal(5)).ToString(),
                    UtcOffset.Parse(Literal("+01:30")).ToString(),
                    UtcOffset.ParseOrNull(Literal("one")).ToString(),
                    FixedOffsetTimeZone(offset).Id,
                    TimeZoneContext.System.Get(Literal("UTC")).Id,
                    TimeZoneContext.System.GetOrNull(Literal("Nowhere/Land")).ToString(),
                    TimeZoneContext.System.GetOrNull(Literal("+03:00")).ToString(),
                    instant.OffsetIn(zone).ToString(), instant.ToLocalDateTime(zone).ToString()
                )
            )
        }

        listOf(2, 0, 11).forEach { hours ->
            val offset = UtcOffset(hours)
            val zone = offset.asTimeZone()
            val instant = Instant.fromEpochSeconds(1_700_000_000L, 0)
            val system = TimeZoneContext.System

            val expected = listOf(
                offset, offset.totalSeconds, zone, zone.id, zone.offset, zone.offsetAt(instant),
                zone.standardOffsetAt(instant), UtcOffset(hours, 30),
                UtcOffset(seconds = 3_661), UtcOffset.orNull(19), UtcOffset.orNull(hours, 15, 5),
                UtcOffset.parse("+01:30"), UtcOffset.parseOrNull("one"),
                FixedOffsetTimeZone(offset).id, system.get("UTC").id,
                system.getOrNull("Nowhere/Land"), system.getOrNull("+03:00"),
                instant.offsetIn(zone), instant.toLocalDateTime(zone)
            )

            assertEquals(expected.map { it.toString() }, computed(hours).values)
        }
    }

    // The server gives its own time zone, its own zones and its own clock.
    @Test
    fun serverSystem() = datetime { client ->
        val system by client.programs.creating(output = Results) {
            val zone by TimeZoneContext.System.CurrentTimeZone()

            Results(
                ListOf(
                    TimeZoneContext.System.CurrentTimeZoneId(),
                    zone.Id,
                    TimeZoneContext.System.AvailableZoneIds().Contains(Literal("UTC")).ToString(),
                    Clock.System.TodayIn(Literal(TimeZone.UTC)).ToString()
                )
            )
        }

        val before = Clock.System.now().toLocalDateTime(TimeZone.UTC).date
        val values = system().values
        val after = Clock.System.now().toLocalDateTime(TimeZone.UTC).date

        assertEquals(TimeZoneContext.System.currentTimeZoneId(), values[0])
        assertEquals(TimeZoneContext.System.currentTimeZone().id, values[1])
        assertEquals(("UTC" in TimeZoneContext.System.availableZoneIds()).toString(), values[2])
        assertTrue(values[3] == before.toString() || values[3] == after.toString())
    }

    @Test
    fun instants() = datetime { client ->
        val computed by client.programs.creating(Long.adapter, Results) { seconds ->
            val instant by Instant.FromEpochSeconds(seconds, Literal(0))
            val other by Instant.FromEpochSeconds(Literal(1_800_000_000L), Literal(5))
            val zone by Literal(TimeZone.UTC)
            val earliest by Literal(TransitionHandler.FIND_EARLIEST_VALID_TIME)
            val period by Literal(DateTimePeriod(months = 1, hours = 2))
            val month by Literal(DateTimeUnit.MONTH)
            val hour by Literal(DateTimeUnit.HOUR)
            val unit by Literal(DateTimeUnit.DAY as DateTimeUnit)

            Results(
                ListOf(
                    instant.Plus(period, zone).ToString(),
                    instant.Plus(period, zone, earliest).ToString(),
                    instant.Minus(period, zone).ToString(),
                    instant.PeriodUntil(other, zone).ToString(),
                    instant.PeriodFrom(other, zone).ToString(),
                    instant.Until(other, unit, zone).ToString(),
                    instant.Until(other, hour).ToString(),
                    instant.DaysUntil(other, zone).ToString(),
                    instant.MonthsUntil(other, zone).ToString(),
                    instant.YearsUntil(other, zone, earliest).ToString(),
                    instant.Plus(Literal(3), unit, zone).ToString(),
                    instant.Minus(Literal(3), unit, zone).ToString(),
                    instant.Plus(Literal(4), hour).ToString(),
                    instant.Minus(Literal(4), hour).ToString(),
                    instant.Plus(Literal(5L), unit, zone).ToString(),
                    instant.Minus(Literal(5L), unit, zone).ToString(),
                    instant.Plus(Literal(6L), hour).ToString(),
                    instant.Minus(Literal(6L), hour).ToString(),
                    instant.Minus(other, unit, zone).ToString(),
                    instant.Minus(other, hour).ToString(),
                    instant.Plus(Literal(2), month, zone).ToString()
                )
            )
        }

        listOf(1_700_000_000L, 0L, -86_400L).forEach { seconds ->
            val instant = Instant.fromEpochSeconds(seconds, 0)
            val other = Instant.fromEpochSeconds(1_800_000_000L, 5)
            val zone = TimeZone.UTC
            val earliest = TransitionHandler.FIND_EARLIEST_VALID_TIME
            val period = DateTimePeriod(months = 1, hours = 2)
            val hour = DateTimeUnit.HOUR
            val unit: DateTimeUnit = DateTimeUnit.DAY

            val expected = listOf(
                instant.plus(period, zone), instant.plus(period, zone, earliest),
                instant.minus(period, zone), instant.periodUntil(other, zone),
                instant.periodFrom(other, zone), instant.until(other, unit, zone),
                instant.until(other, hour), instant.daysUntil(other, zone),
                instant.monthsUntil(other, zone), instant.yearsUntil(other, zone, earliest),
                instant.plus(3, unit, zone), instant.minus(3, unit, zone),
                instant.plus(4, hour), instant.minus(4, hour), instant.plus(5L, unit, zone),
                instant.minus(5L, unit, zone), instant.plus(6L, hour), instant.minus(6L, hour),
                instant.minus(other, unit, zone), instant.minus(other, hour),
                instant.plus(2, DateTimeUnit.MONTH, zone)
            )

            assertEquals(expected.map { it.toString() }, computed(seconds).values)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Periods and units
    ///////////////////////////////////////////////////////////////////////////

    @Test
    fun periodsAndUnits() = datetime { client ->
        val computed by client.programs.creating(Int.adapter, Results) { count ->
            val period by DateTimePeriod(count, Literal(14), Literal(3), Literal(25))
            val dates by DatePeriod(count, Literal(1))
            val seconds by Literal(DateTimeUnit.SECOND)
            val days by Literal(DateTimeUnit.DAY)
            val months by Literal(DateTimeUnit.MONTH)

            Results(
                ListOf(
                    period.ToString(), period.Years.ToString(), period.Months.ToString(),
                    period.Days.ToString(), period.Hours.ToString(), period.Minutes.ToString(),
                    period.Seconds.ToString(), period.Nanoseconds.ToString(),
                    dates.ToString(), dates.Days.ToString(),
                    DateTimePeriod(
                        Literal(1), Literal(2), Literal(3), Literal(4), Literal(5), Literal(6),
                        Literal(7L)
                    ).ToString(),
                    DatePeriod(Literal(1), Literal(2), Literal(3)).ToString(),
                    DateTimePeriod.Parse(Literal("P1Y2M3DT4H")).ToString(),
                    DateTimePeriod.ParseOrNull(Literal("a year")).ToString(),
                    DatePeriod.Parse(Literal("P1Y2M3D")).ToString(),
                    DatePeriod.ParseOrNull(Literal("PT4H")).ToString(),
                    Literal(90.seconds).ToDateTimePeriod().ToString(),
                    (seconds * count).ToString(), (seconds * count).Nanoseconds.ToString(),
                    (seconds * count).Duration.ToString(),
                    (days * count).ToString(), (days * count).Days.ToString(),
                    (months * count).ToString(), (months * count).Months.ToString(),
                    (Literal(DateTimeUnit.WEEK as DateTimeUnit) * count).ToString()
                )
            )
        }

        listOf(2, 7).forEach { count ->
            val period = DateTimePeriod(count, 14, 3, 25)
            val dates = DatePeriod(count, 1)

            val expected = listOf(
                period, period.years, period.months, period.days, period.hours, period.minutes,
                period.seconds, period.nanoseconds, dates, dates.days,
                DateTimePeriod(1, 2, 3, 4, 5, 6, 7L), DatePeriod(1, 2, 3),
                DateTimePeriod.parse("P1Y2M3DT4H"), DateTimePeriod.parseOrNull("a year"),
                DatePeriod.parse("P1Y2M3D"), DatePeriod.parseOrNull("PT4H"),
                90.seconds.toDateTimePeriod(), DateTimeUnit.SECOND * count,
                (DateTimeUnit.SECOND * count).nanoseconds, (DateTimeUnit.SECOND * count).duration,
                DateTimeUnit.DAY * count, (DateTimeUnit.DAY * count).days,
                DateTimeUnit.MONTH * count, (DateTimeUnit.MONTH * count).months,
                (DateTimeUnit.WEEK as DateTimeUnit) * count
            )

            assertEquals(expected.map { it.toString() }, computed(count).values)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Failures
    ///////////////////////////////////////////////////////////////////////////

    // A function fails like its counterpart of kotlinx-datetime: the caller gets the same
    // exception, with the same message, and a program catches it as its fault.
    @Test
    fun faults() = datetime { client ->
        val shifted by client.programs.creating(Int.adapter, String.adapter) { years ->
            Literal(LocalDate(2026, 12, 22)).Plus(years, Literal(DateTimeUnit.YEAR)).ToString()
        }

        val caught by client.programs.creating(Int.adapter, String.adapter) { years ->
            val text by Try {
                Literal(LocalDate(2026, 12, 22)).Plus(years, Literal(DateTimeUnit.YEAR))
                    .ToString()
            }.Catch(DateTimeArithmeticFault) {
                Literal("out of range")
            }

            text
        }

        val zone by client.programs.creating(String.adapter, String.adapter) { id ->
            TimeZoneContext.System.Get(id).Id
        }

        val overflow = assertFailsWith<DateTimeArithmeticException> {
            LocalDate(2026, 12, 22).plus(Int.MAX_VALUE, DateTimeUnit.YEAR)
        }

        val unknown = assertFailsWith<IllegalArgumentException> {
            TimeZoneContext.System.get("Nowhere/Land")
        }

        assertEquals("2027-12-22", shifted(1))
        assertEquals("out of range", caught(Int.MAX_VALUE))

        val shiftFailure = assertFailsWith<DateTimeArithmeticException> { shifted(Int.MAX_VALUE) }
        val zoneFailure = assertFailsWith<IllegalArgumentException> { zone("Nowhere/Land") }

        assertEquals(overflow.message, shiftFailure.message)
        assertEquals(unknown::class, zoneFailure::class)
        assertEquals(unknown.message, zoneFailure.message)
    }

    // A function of a service that depends on the datetime service fails with its faults too.
    @Test
    fun faultsBetweenServices() = datetime { client ->
        val day = LocalDate(2026, 12, 22)

        val overflow = assertFailsWith<DateTimeArithmeticException> {
            day.plus(Int.MAX_VALUE, DateTimeUnit.YEAR)
        }

        val failure = assertFailsWith<DateTimeArithmeticException> {
            client.shift(day, Int.MAX_VALUE)
        }

        assertEquals(LocalDate(2027, 12, 22), client.shift(day, 1))
        assertEquals(overflow.message, failure.message)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun datetime(
        block: suspend (RemexClient<CalendarClientEnvironment>) -> Unit
    ) = runTest {
        val transport = MemoryTransport()
        val server = RemexServer.local(CalendarServerEnvironment(), transport)
        val client = RemexClient(CalendarClientEnvironment(), transport)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
