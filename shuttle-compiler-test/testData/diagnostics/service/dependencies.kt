// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Service

@Service(id = "test.ClockService")
interface ClockService {

    fun now(): Long
}

@Service(id = "test.OtherService")
interface OtherService

@Service(id = "test.CalendarService", dependencies = [ClockService::class])
interface CalendarService

@ClientService(ClockService::class)
class ClockClientService

@ClientService(ClockService::class)
class OtherClockClientService

@ClientService(OtherService::class)
class OtherClientService

@ClientService(CalendarService::class, dependencies = [ClockClientService::class])
class CalendarClientService

// Each service the service depends on needs one implementation.
<!MISSING_DEPENDENCY!>@ClientService(CalendarService::class)<!>
class MissingClientService

<!MISSING_DEPENDENCY!>@ClientService(CalendarService::class, dependencies = [<!UNDECLARED_DEPENDENCY!>OtherClientService::class<!>])<!>
class UndeclaredClientService

<!CONFLICTING_IMPLEMENTATIONS!>@ClientService(
    CalendarService::class,
    dependencies = [ClockClientService::class, OtherClockClientService::class]
)<!>
class TwiceClientService

// The environment gets the clock through the calendar, and a second one listed.
<!CONFLICTING_IMPLEMENTATIONS!>@ClientEnvironment(CalendarClientService::class, OtherClockClientService::class)<!>
interface ConflictingEnvironment

@ClientEnvironment(CalendarClientService::class)
interface ValidEnvironment
