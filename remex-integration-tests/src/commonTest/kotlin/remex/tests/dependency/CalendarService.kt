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
