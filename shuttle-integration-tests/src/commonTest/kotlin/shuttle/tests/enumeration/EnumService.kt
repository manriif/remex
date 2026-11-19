package shuttle.tests.enumeration

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Fault
import shuttle.annotation.FunctionOutput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.stdlib.IllegalStateException

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// No composite maps it, so it crosses as the position of its entry.
enum class Level { Low, Medium, High }

@FunctionOutput
class Report(val level: Level, val all: List<Level>, val missing: Level?)

@ProgramOutput
class Graded(val level: Level, val label: String)

// A fault holding an enum, like SQLiteException holding its result code, and a composite.
@Fault
class LevelRefused(
    val level: Level,
    val retry: Duration,
    message: String
) : IllegalStateException(message)

class LevelRefusedException(
    val level: Level,
    val retry: Duration,
    message: String
) : kotlin.IllegalStateException(message)

@Service(id = "test.EnumService", faults = [LevelRefused::class])
interface EnumService {

    // Refuses the highest level.
    fun accept(level: Level): Level


    fun next(level: Level): Level

    fun describe(level: Level?): String

    fun levels(): List<Level>

    fun Level.weight(): Int

    fun report(level: Level): Report

    // The level the chooser gives for each one, from the highest.
    fun choose(chooser: (Level) -> Level): List<Level>
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

// Both directions of the fault, written once for the client and the server.
interface EnumFaults : EnumService.Faults {

    override fun levelRefused(throwable: Throwable): LevelRefused? =
        (throwable as? LevelRefusedException)?.let {
            LevelRefused(it.level, it.retry, it.message.orEmpty())
        }

    override fun levelRefused(model: LevelRefused, cause: Throwable?): LevelRefusedException =
        LevelRefusedException(model.level, model.retry, model.message.orEmpty())
}

@ServerService(EnumService::class)
class EnumServerService : EnumFaults {

    override fun accept(level: Level): Level {
        if (level == Level.High) {
            throw LevelRefusedException(level, 3.seconds, "too high")
        }

        return level
    }

    override fun next(level: Level): Level = Level.entries[(level.ordinal + 1) % Level.entries.size]

    override fun describe(level: Level?): String = level?.name ?: "none"

    override fun levels(): List<Level> = Level.entries

    override fun weight(receiver: Level): Int = (receiver.ordinal + 1) * 10

    override fun report(level: Level): Report = Report(level, Level.entries, null)

    override fun choose(chooser: (Level) -> Level): List<Level> =
        Level.entries.reversed().map(chooser)
}

@ServerEnvironment(EnumServerService::class)
interface EnumServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(EnumService::class)
class EnumClientService : EnumFaults

@ClientEnvironment(EnumClientService::class)
interface EnumClientEnvironment
