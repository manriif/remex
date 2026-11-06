package shuttle.dependency

import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Function
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.dependency.clock.ClockClientService
import shuttle.dependency.clock.ClockServerService
import shuttle.dependency.clock.ClockService
import shuttle.dependency.clock.ClockTimer
import shuttle.dependency.clock.Timer

@Service(
    id = "test.CalendarService",
    functions = [
        Function("label", Long::class, String::class),
        Function("elapsed", Timer::class, Long::class)
    ],
    dependencies = [ClockService::class]
)
interface CalendarService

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
abstract class CalendarClientService

@ClientEnvironment(CalendarClientService::class)
interface CalendarClientEnvironment
