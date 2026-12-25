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
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.YearMonth
import kotlinx.datetime.plus
import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.Model
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.kotlinx.datetime.DatetimeService
import remex.kotlinx.datetime.client.DatetimeClientService

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// What a program gives for the functions it calls, as strings, which a test compares with what
// kotlinx-datetime gives for the same calls on the same platform.
@Model
class Results(val values: List<String>)

// One value of each type of kotlinx-datetime that crosses.
@Model
class Moment(
    val date: LocalDate,
    val time: LocalTime,
    val dateTime: LocalDateTime,
    val yearMonth: YearMonth,
    val week: LocalIsoWeekDate,
    val offset: UtcOffset,
    val zone: TimeZone,
    val fixedZone: FixedOffsetTimeZone,
    val period: DateTimePeriod,
    val datePeriod: DatePeriod,
    val unit: DateTimeUnit,
    val dayUnit: DateTimeUnit.DayBased,
    val month: Month,
    val day: DayOfWeek,
    val handler: TransitionHandler,
    val missing: LocalDate?
)

// A service of an application, which takes the types of kotlinx-datetime through its dependency.
@Service(id = "test.Calendar", dependencies = [DatetimeService::class])
interface CalendarService {

    fun echo(moment: Moment): Moment

    fun nextDay(day: LocalDate): LocalDate

    fun shift(day: LocalDate, years: Int): LocalDate
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

@ServerService(CalendarService::class, dependencies = [DatetimeServerService::class])
class CalendarServerService {

    override fun echo(moment: Moment): Moment = moment

    override fun nextDay(day: LocalDate): LocalDate = day.plus(1, DateTimeUnit.DAY)

    // Throws the exception of kotlinx-datetime when the year leaves its range.
    override fun shift(day: LocalDate, years: Int): LocalDate = day.plus(years, DateTimeUnit.YEAR)
}

@ServerEnvironment(CalendarServerService::class)
interface CalendarServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(CalendarService::class, dependencies = [DatetimeClientService::class])
class CalendarClientService

@ClientEnvironment(CalendarClientService::class)
interface CalendarClientEnvironment
