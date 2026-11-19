package shuttle.tests.dependency.clock

import shuttle.annotation.ClientService
import shuttle.annotation.ResourceBinding
import shuttle.annotation.ServerService
import shuttle.annotation.Service

// A resource of the dependency, which the dependent service takes.
interface Timer

class ClockTimer(val ticks: Long) : AutoCloseable {

    override fun close() {}
}

@Service(
    id = "test.ClockService",
    resources = [Timer::class]
)
interface ClockService {

    fun now(): Long

    fun start(): Timer
}

// Built without arguments, so environments get it by default.
// It binds the timer for the services depending on it too.
@ServerService(ClockService::class, resources = [ResourceBinding(Timer::class, ClockTimer::class)])
class ClockServerService {

    override fun now(): Long = 42

    override fun start(): ClockTimer = ClockTimer(7)
}

@ClientService(ClockService::class)
class ClockClientService
