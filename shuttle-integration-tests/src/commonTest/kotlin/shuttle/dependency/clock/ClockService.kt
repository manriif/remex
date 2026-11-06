package shuttle.dependency.clock

import shuttle.annotation.ClientService
import shuttle.annotation.Function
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
    functions = [
        Function("now", Unit::class, Long::class),
        Function("start", Unit::class, Timer::class)
    ],
    resources = [Timer::class]
)
interface ClockService

// Built without arguments, so environments get it by default.
// It binds the timer for the services depending on it too.
@ServerService(ClockService::class, resources = [ResourceBinding(Timer::class, ClockTimer::class)])
class ClockServerService {

    override fun now(): Long = 42

    override fun start(): ClockTimer = ClockTimer(7)
}

@ClientService(ClockService::class)
abstract class ClockClientService
