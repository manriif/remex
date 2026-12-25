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

import kotlinx.datetime.DateTimePeriod
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalIsoWeekDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.YearMonth
import kotlinx.datetime.number
import kotlinx.datetime.toLocalIsoWeekDate
import remex.adapter.Mapper

private const val MONTHS_PER_YEAR = 12

///////////////////////////////////////////////////////////////////////////
// Dates and times
///////////////////////////////////////////////////////////////////////////

/**
 * Maps a `LocalDate` to its days from 1970-01-01.
 */
public object LocalDateMapper : Mapper<LocalDate, Long> {

    override fun map(value: LocalDate): Long = value.toEpochDays()

    override fun unmap(transfer: Long): LocalDate = LocalDate.fromEpochDays(transfer)
}

/**
 * Maps a `LocalTime` to its nanoseconds from the start of the day.
 */
public object LocalTimeMapper : Mapper<LocalTime, Long> {

    override fun map(value: LocalTime): Long = value.toNanosecondOfDay()

    override fun unmap(transfer: Long): LocalTime = LocalTime.fromNanosecondOfDay(transfer)
}

/**
 * Maps a `LocalDateTime` to the days of its date and the nanoseconds of its time.
 */
public object LocalDateTimeMapper : Mapper<LocalDateTime, LocalDateTimeParts> {

    override fun map(value: LocalDateTime): LocalDateTimeParts =
        LocalDateTimeParts(value.date.toEpochDays(), value.time.toNanosecondOfDay())

    override fun unmap(transfer: LocalDateTimeParts): LocalDateTime = LocalDateTime(
        date = LocalDate.fromEpochDays(transfer.epochDays),
        time = LocalTime.fromNanosecondOfDay(transfer.nanosecondOfDay)
    )
}

/**
 * Maps a `YearMonth` to its months from January of the year 0.
 */
public object YearMonthMapper : Mapper<YearMonth, Long> {

    override fun map(value: YearMonth): Long =
        value.year.toLong() * MONTHS_PER_YEAR + (value.month.number - 1)

    override fun unmap(transfer: Long): YearMonth = YearMonth(
        year = transfer.floorDiv(MONTHS_PER_YEAR).toInt(),
        month = transfer.mod(MONTHS_PER_YEAR) + 1
    )
}

/**
 * Maps a `LocalIsoWeekDate` to the days of its date from 1970-01-01.
 */
public object LocalIsoWeekDateMapper : Mapper<LocalIsoWeekDate, Long> {

    override fun map(value: LocalIsoWeekDate): Long = value.toLocalDate().toEpochDays()

    override fun unmap(transfer: Long): LocalIsoWeekDate =
        LocalDate.fromEpochDays(transfer).toLocalIsoWeekDate()
}

///////////////////////////////////////////////////////////////////////////
// Offsets and time zones
///////////////////////////////////////////////////////////////////////////

/**
 * Maps a `UtcOffset` to its seconds.
 */
public object UtcOffsetMapper : Mapper<UtcOffset, Int> {

    override fun map(value: UtcOffset): Int = value.totalSeconds

    override fun unmap(transfer: Int): UtcOffset = UtcOffset(seconds = transfer)
}

/**
 * Maps a `TimeZone` to its id, like `Europe/Paris`. Each side builds the time zone back from the
 * time zone database of its own system, so a zone that the other side does not know fails there
 * with kotlinx-datetime's `IllegalTimeZoneException`.
 */
public object TimeZoneMapper : Mapper<TimeZone, String> {

    override fun map(value: TimeZone): String = value.id

    override fun unmap(transfer: String): TimeZone = TimeZoneContext.System.get(transfer)
}

/**
 * Maps a built-in `TransitionHandler` to its place among them. A handler that an application
 * wrote is code, which does not cross.
 */
public object TransitionHandlerMapper : Mapper<TransitionHandler, Int> {

    private val Handlers = listOf(
        TransitionHandler.USE_OFFSET_BEFORE,
        TransitionHandler.FIND_EARLIEST_VALID_TIME,
        TransitionHandler.REQUIRE_RESOLVED,
        TransitionHandler.REJECT_TRANSITIONS
    )

    override fun map(value: TransitionHandler): Int {
        val index = Handlers.indexOfFirst { it === value }

        require(index >= 0) { "Only the built-in transition handlers cross" }
        return index
    }

    override fun unmap(transfer: Int): TransitionHandler =
        requireNotNull(Handlers.getOrNull(transfer)) { "Unknown transition handler $transfer" }
}

///////////////////////////////////////////////////////////////////////////
// Periods and units
///////////////////////////////////////////////////////////////////////////

/**
 * Maps a `DateTimePeriod` to its components. A period without a time component is built back as
 * a `DatePeriod`, like kotlinx-datetime builds it.
 */
public object DateTimePeriodMapper : Mapper<DateTimePeriod, DateTimePeriodParts> {

    override fun map(value: DateTimePeriod): DateTimePeriodParts = DateTimePeriodParts(
        years = value.years,
        months = value.months,
        days = value.days,
        hours = value.hours,
        minutes = value.minutes,
        seconds = value.seconds,
        nanoseconds = value.nanoseconds
    )

    override fun unmap(transfer: DateTimePeriodParts): DateTimePeriod = DateTimePeriod(
        years = transfer.years,
        months = transfer.months,
        days = transfer.days,
        hours = transfer.hours,
        minutes = transfer.minutes,
        seconds = transfer.seconds,
        nanoseconds = transfer.nanoseconds.toLong()
    )
}

/**
 * Maps a `DateTimeUnit` to its length, in months, in days or in nanoseconds.
 */
public object DateTimeUnitMapper : Mapper<DateTimeUnit, DateTimeUnitParts> {

    override fun map(value: DateTimeUnit): DateTimeUnitParts = when (value) {
        is DateTimeUnit.MonthBased -> DateTimeUnitParts(value.months, days = 0, nanoseconds = 0)
        is DateTimeUnit.DayBased -> DateTimeUnitParts(months = 0, value.days, nanoseconds = 0)
        is DateTimeUnit.TimeBased -> DateTimeUnitParts(months = 0, days = 0, value.nanoseconds)
    }

    override fun unmap(transfer: DateTimeUnitParts): DateTimeUnit = when {
        transfer.months != 0 -> DateTimeUnit.MonthBased(transfer.months)
        transfer.days != 0 -> DateTimeUnit.DayBased(transfer.days)
        else -> DateTimeUnit.TimeBased(transfer.nanoseconds)
    }
}
