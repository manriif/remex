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
