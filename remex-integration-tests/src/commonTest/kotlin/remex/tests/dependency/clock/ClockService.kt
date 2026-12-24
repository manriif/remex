@file:Suppress("unused")

package remex.tests.dependency.clock

import remex.annotation.ClientService
import remex.annotation.Fault
import remex.annotation.ResourceBinding
import remex.annotation.ServerService
import remex.annotation.Service
import remex.stdlib.IllegalStateException
import remex.tests.dependency.CalendarClosedException

// A resource of the dependency, which the dependent service takes.
interface Timer

class ClockTimer(val ticks: Long) : AutoCloseable {

    override fun close() {}
}

// A fault of the dependency, which a function of the dependent service raises too.
@Fault
class ClockStopped(val at: Long) : IllegalStateException("Stopped at $at")

class ClockStoppedException(val at: Long) : kotlin.IllegalStateException("Stopped at $at")

@Service(
    id = "test.ClockService",
    faults = [ClockStopped::class],
    dependencies = [ZoneService::class],
    resources = [Timer::class]
)
interface ClockService {

    fun now(): Long

    fun start(): Timer

    fun shut(day: Long)
}

interface ClockFaults : ClockService.Faults {

    override fun clockStopped(throwable: Throwable): ClockStopped? =
        (throwable as? ClockStoppedException)?.let { ClockStopped(it.at) }

    override fun clockStopped(model: ClockStopped, cause: Throwable?): ClockStoppedException =
        ClockStoppedException(model.at)
}

// Built without arguments, so environments get it by default.
// It binds the timer for the services depending on it too.
@ServerService(
    ClockService::class,
    dependencies = [ZoneServerService::class],
    resources = [ResourceBinding(Timer::class, ClockTimer::class)]
)
class ClockServerService : ClockFaults {

    override fun now(): Long = 42

    override fun start(): ClockTimer = ClockTimer(7)

    // Only a fault of the calendar recognizes this exception, and the clock does not depend on
    // the calendar.
    override fun shut(day: Long): Unit = throw CalendarClosedException(day)
}

@ClientService(ClockService::class, dependencies = [ZoneClientService::class])
class ClockClientService : ClockFaults
