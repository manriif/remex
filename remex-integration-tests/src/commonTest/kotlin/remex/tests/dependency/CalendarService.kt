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
@file:Suppress("unused")

package remex.tests.dependency

import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.Fault
import remex.annotation.Model
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.stdlib.IllegalStateException
import remex.tests.dependency.clock.ClockClientService
import remex.tests.dependency.clock.ClockServerService
import remex.tests.dependency.clock.ClockService
import remex.tests.dependency.clock.ClockStoppedException
import remex.tests.dependency.clock.ClockTimer
import remex.tests.dependency.clock.Timer
import remex.tests.dependency.clock.ZoneUnknownException

// A fault of the dependent service, which the functions of the dependency never raise.
@Fault
class CalendarClosed(val day: Long) : IllegalStateException("Closed on $day")

class CalendarClosedException(val day: Long) : kotlin.IllegalStateException("Closed on $day")

@Service(
    id = "test.CalendarService",
    faults = [CalendarClosed::class],
    dependencies = [ClockService::class]
)
interface CalendarService {

    fun label(value: Long): String

    fun elapsed(value: Timer): Long
}

interface CalendarFaults : CalendarService.Faults {

    override fun calendarClosed(throwable: Throwable): CalendarClosed? =
        (throwable as? CalendarClosedException)?.let { CalendarClosed(it.day) }

    override fun calendarClosed(model: CalendarClosed, cause: Throwable?): CalendarClosedException =
        CalendarClosedException(model.day)
}

@Model
class Moment(val label: String, val elapsed: Long)

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

@ServerService(CalendarService::class, dependencies = [ClockServerService::class])
class CalendarServerService : CalendarFaults {

    // A negative value fails with an exception of the clock, and zero with one of the zones,
    // which the clock depends on.
    override fun label(value: Long): String = when {
        value < 0 -> throw ClockStoppedException(value)
        value == 0L -> throw ZoneUnknownException("nowhere")
        else -> "at $value"
    }

    override fun elapsed(value: ClockTimer): Long = value.ticks
}

// Lists the calendar only, the clock comes with it.
@ServerEnvironment(CalendarServerService::class)
interface CalendarServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(CalendarService::class, dependencies = [ClockClientService::class])
class CalendarClientService : CalendarFaults

@ClientEnvironment(CalendarClientService::class)
interface CalendarClientEnvironment
