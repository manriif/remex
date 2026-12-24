@file:Suppress("unused")

package remex.tests.evolution

import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.Fault
import remex.annotation.Model
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.stdlib.IllegalStateException

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// The current version of the service. The older one, in the package v1, knows fewer cases of
// each hierarchy, in another order.
enum class Level { Low, Medium, High, Critical }

@Model
sealed interface Shape {

    @Model
    class Circle(val radius: Double) : Shape

    @Model
    class Hexagon(val side: Double) : Shape

    @Model
    class Square(val side: Double) : Shape
}

sealed class Signal {

    data object Hangup : Signal()

    data object Kill : Signal()

    data object Pause : Signal()
}

@Fault
class LevelRefused(val level: Level, message: String) : IllegalStateException(message)

class LevelRefusedException(val level: Level) : kotlin.IllegalStateException("refused")

@Service(id = "test.Evolution", faults = [LevelRefused::class])
interface EvolutionService {

    fun levelOf(name: String): Level

    fun levelName(level: Level): String

    fun shapeOf(name: String): Shape

    fun area(shape: Shape): Double

    fun signalOf(name: String): Signal

    fun signalName(signal: Signal): String

    // Refuses the level of that name.
    fun refuse(name: String)
}

// Both directions of the fault, written once for the client and the server.
interface EvolutionFaults : EvolutionService.Faults {

    override fun levelRefused(throwable: Throwable): LevelRefused? =
        (throwable as? LevelRefusedException)?.let { LevelRefused(it.level, it.message.orEmpty()) }

    override fun levelRefused(model: LevelRefused, cause: Throwable?): LevelRefusedException =
        LevelRefusedException(model.level)
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

@ServerService(EvolutionService::class)
class EvolutionServerService : EvolutionFaults {

    override fun levelOf(name: String): Level = Level.valueOf(name)

    override fun levelName(level: Level): String = level.name

    override fun shapeOf(name: String): Shape = when (name) {
        "circle" -> Shape.Circle(1.0)
        "hexagon" -> Shape.Hexagon(1.0)
        else -> Shape.Square(2.0)
    }

    override fun area(shape: Shape): Double = when (shape) {
        is Shape.Circle -> 3.0 * shape.radius * shape.radius
        is Shape.Hexagon -> 2.5 * shape.side * shape.side
        is Shape.Square -> shape.side * shape.side
    }

    override fun signalOf(name: String): Signal = when (name) {
        "Hangup" -> Signal.Hangup
        "Kill" -> Signal.Kill
        else -> Signal.Pause
    }

    override fun signalName(signal: Signal): String = signal.toString()

    override fun refuse(name: String): Unit = throw LevelRefusedException(Level.valueOf(name))
}

@ServerEnvironment(EvolutionServerService::class)
interface EvolutionServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(EvolutionService::class)
class EvolutionClientService : EvolutionFaults

@ClientEnvironment(EvolutionClientService::class)
interface EvolutionClientEnvironment
