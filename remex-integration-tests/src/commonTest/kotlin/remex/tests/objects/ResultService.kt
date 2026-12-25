/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
@file:Suppress("unused")

package remex.tests.objects

import remex.adapter.Mapper
import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.Composite
import remex.annotation.Model
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service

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

// A hierarchy whose mapper may give a value that stands for none of its objects, like the mapper
// of a newer server that knows one more.
sealed class Tone(val code: Int) {

    data object Low : Tone(1)

    data object High : Tone(2)
}

object ToneMapper : Mapper<Tone, Int> {

    var shift = 0

    override fun map(value: Tone): Int = value.code + shift

    override fun unmap(transfer: Int): Tone = if (transfer == Tone.Low.code) Tone.Low else Tone.High
}

// A hierarchy of objects no composite maps, whose groups share objects, like Ksqlite's text
// encodings. Each group crosses as the objects of the root.
sealed interface Encoding {

    sealed interface Bind : Encoding

    sealed interface Value : Encoding

    sealed class Constant(val code: Int) : Encoding

    data object Utf8 : Constant(1), Bind, Value

    data object Utf16 : Constant(2), Bind

    data object Utf32 : Constant(4)
}

// A tree of objects no composite maps, like Ksqlite's cipher parameter prefixes.
sealed class Prefix(val value: String) {

    sealed class ReadWrite(value: String) : Prefix(value)

    data object None : ReadWrite("")

    data object Max : Prefix("max:")
}

@Model
class Outcome(val code: ResultCode, val message: String)

@Service(
    id = "test.ResultService",
    composites = [
        Composite(Signal::class, SignalMapper::class),
        Composite(Tone::class, ToneMapper::class)
    ]
)
interface ResultService {

    fun code(value: Int): ResultCode

    fun describe(code: ResultCode): String

    fun outcome(value: Int): Outcome

    val ResultCode.number: Int

    fun mode(code: ResultCode): Mode

    fun signal(code: Int): Signal

    // A subtype of a composite crosses through its mapper.
    fun strongest(): Signal.Stop

    fun stopped(signal: Signal.Stop): String

    // An object of a composite crosses through its mapper too, before the next input.
    fun killed(signal: Signal.Stop.Kill, code: Int): String

    fun named(signal: Signal): String

    fun tone(code: Int): Tone

    // Subtypes of hierarchies of objects cross as the objects of their root.
    fun describePrefix(prefix: Prefix): String

    fun describeReadWrite(prefix: Prefix.ReadWrite): String

    fun describeEncoding(encoding: Encoding): String

    fun describeBind(encoding: Encoding.Bind): String

    fun valueEncoding(): Encoding.Value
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

    override fun strongest(): Signal.Stop = Signal.Stop.Kill

    override fun stopped(signal: Signal.Stop): String = signal.toString()

    override fun killed(signal: Signal.Stop.Kill, code: Int): String = "$signal $code"

    override fun named(signal: Signal): String = signal.toString()

    override fun tone(code: Int): Tone = ToneMapper.unmap(code)

    override fun describePrefix(prefix: Prefix): String = prefix.toString()

    override fun describeReadWrite(prefix: Prefix.ReadWrite): String = prefix.toString()

    override fun describeEncoding(encoding: Encoding): String = encoding.toString()

    override fun describeBind(encoding: Encoding.Bind): String = encoding.toString()

    override fun valueEncoding(): Encoding.Value = Encoding.Utf8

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
