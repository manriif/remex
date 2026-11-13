package shuttle.objects

import shuttle.annotation.ClientEnvironment
import shuttle.adapter.Mapper
import shuttle.annotation.ClientService
import shuttle.annotation.Composite
import shuttle.annotation.FunctionOutput
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// A result code shaped like Ksqlite's SqliteResultCode: a primary code is the companion of its
// class, its extended codes are objects of that class.
sealed class ResultCode(val code: Int) {

    sealed class Failure(code: Int) : ResultCode(code)

    sealed class ERROR(code: Int) : Failure(code) {

        data object RETRY : ERROR(513)

        data object SNAPSHOT : ERROR(769)

        companion object : ERROR(1) {

            override fun toString(): String = "ERROR"
        }
    }

    sealed class BUSY(code: Int) : Failure(code) {

        data object TIMEOUT : BUSY(773)

        companion object : BUSY(5) {

            override fun toString(): String = "BUSY"
        }
    }

    data object OK : ResultCode(0)
}

// A second hierarchy in the same service, whose generated When gets its own JVM name.
sealed interface Mode {

    data object Read : Mode

    data object Write : Mode
}

// A hierarchy of objects a composite maps, which crosses as its code, so both sides may know
// different objects until one crosses.
sealed class Signal(val code: Int) {

    sealed class Stop(code: Int) : Signal(code) {

        data object Kill : Stop(9)

        companion object : Stop(15) {

            override fun toString(): String = "Stop"
        }
    }

    data object Hangup : Signal(1)
}

object SignalMapper : Mapper<Signal, Int> {

    private val signals = listOf(Signal.Hangup, Signal.Stop, Signal.Stop.Kill)

    override fun map(value: Signal): Int = value.code

    override fun unmap(transfer: Int): Signal = signals.single { it.code == transfer }
}

@FunctionOutput
class Outcome(val code: ResultCode, val message: String)

@Service(
    id = "test.ResultService",
    composites = [Composite(Signal::class, SignalMapper::class)]
)
interface ResultService {

    fun code(value: Int): ResultCode

    fun describe(code: ResultCode): String

    fun outcome(value: Int): Outcome

    val ResultCode.number: Int

    fun mode(code: ResultCode): Mode

    fun signal(code: Int): Signal
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

@ServerService(ResultService::class)
class ResultServerService {

    private val codes = listOf(
        ResultCode.OK,
        ResultCode.ERROR,
        ResultCode.ERROR.RETRY,
        ResultCode.ERROR.SNAPSHOT,
        ResultCode.BUSY,
        ResultCode.BUSY.TIMEOUT
    )

    override fun code(value: Int): ResultCode = codes.single { it.code == value }

    override fun describe(code: ResultCode): String = code.toString()

    override fun outcome(value: Int): Outcome = Outcome(code(value), "code $value")

    override fun number(receiver: ResultCode): Int = receiver.code

    override fun signal(code: Int): Signal = SignalMapper.unmap(code)

    override fun mode(code: ResultCode): Mode =
        if (code is ResultCode.Failure) Mode.Read else Mode.Write
}

@ServerEnvironment(ResultServerService::class)
interface ResultServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(ResultService::class)
class ResultClientService

@ClientEnvironment(ResultClientService::class)
interface ResultClientEnvironment
