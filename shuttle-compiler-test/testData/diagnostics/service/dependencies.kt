// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Function
import shuttle.annotation.Service

@Service(id = "test.ClockService", functions = [Function("now", Unit::class, Long::class)])
interface ClockService

@Service(id = "test.OtherService")
interface OtherService

@Service(id = "test.CalendarService", dependencies = [ClockService::class])
interface CalendarService

@ClientService(ClockService::class)
abstract class ClockClientService

@ClientService(ClockService::class)
abstract class OtherClockClientService

@ClientService(OtherService::class)
abstract class OtherClientService

@ClientService(CalendarService::class, dependencies = [ClockClientService::class])
abstract class CalendarClientService

// Each service the service depends on needs one implementation.
<!MISSING_DEPENDENCY!>@ClientService(CalendarService::class)<!>
abstract class MissingClientService

<!MISSING_DEPENDENCY, UNDECLARED_DEPENDENCY!>@ClientService(CalendarService::class, dependencies = [OtherClientService::class])<!>
abstract class UndeclaredClientService

<!CONFLICTING_IMPLEMENTATIONS!>@ClientService(
    CalendarService::class,
    dependencies = [ClockClientService::class, OtherClockClientService::class]
)<!>
abstract class TwiceClientService

// The environment gets the clock through the calendar, and a second one listed.
<!CONFLICTING_IMPLEMENTATIONS!>@ClientEnvironment(CalendarClientService::class, OtherClockClientService::class)<!>
interface ConflictingEnvironment

@ClientEnvironment(CalendarClientService::class)
interface ValidEnvironment
