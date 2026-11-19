package shuttle.tests.dependency

import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.tests.dependency.clock.ClockClientService
import shuttle.tests.dependency.clock.ClockServerService
import shuttle.tests.dependency.clock.ClockService
import shuttle.tests.dependency.clock.ClockTimer
import shuttle.tests.dependency.clock.Timer

@Service(
    id = "test.CalendarService",
    dependencies = [ClockService::class]
)
interface CalendarService {

    fun label(value: Long): String

    fun elapsed(value: Timer): Long
}

@ProgramOutput
class Moment(val label: String, val elapsed: Long)

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

@ServerService(CalendarService::class, dependencies = [ClockServerService::class])
class CalendarServerService {

    override fun label(value: Long): String = "at $value"

    override fun elapsed(value: ClockTimer): Long = value.ticks
}

// Lists the calendar only, the clock comes with it.
@ServerEnvironment(CalendarServerService::class)
interface CalendarServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(CalendarService::class, dependencies = [ClockClientService::class])
class CalendarClientService

@ClientEnvironment(CalendarClientService::class)
interface CalendarClientEnvironment
