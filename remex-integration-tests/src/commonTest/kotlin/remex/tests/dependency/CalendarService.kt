package remex.tests.dependency

import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.ProgramOutput
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.tests.dependency.clock.ClockClientService
import remex.tests.dependency.clock.ClockServerService
import remex.tests.dependency.clock.ClockService
import remex.tests.dependency.clock.ClockTimer
import remex.tests.dependency.clock.Timer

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
