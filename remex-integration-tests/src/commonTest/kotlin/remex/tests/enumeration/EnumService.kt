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

package remex.tests.enumeration

import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.Fault
import remex.annotation.Model
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.stdlib.IllegalStateException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// No composite maps it, so it crosses as the position of its entry.
enum class Level { Low, Medium, High }

@Model
class Report(val level: Level, val all: List<Level>, val missing: Level?)

@Model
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
