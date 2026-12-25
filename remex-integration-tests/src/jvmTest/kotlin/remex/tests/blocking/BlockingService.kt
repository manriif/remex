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

package remex.tests.blocking

import remex.annotation.Blocking
import remex.annotation.ClientCallback
import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

@Service(id = "test.BlockingService")
interface BlockingService {

    // Blocks until released, then gives the thread it ran on.
    fun hold(): String

    fun release()

    fun threadName(): String

    // Calls the action with each number below the count, then gives the thread it ran on.
    fun each(count: Int, action: (Int) -> Unit): String

    fun weight(value: Int): Int

    // Keeps the action, which a later blocking call runs under the lock.
    fun keep(action: (Int) -> Int)

    fun runKept(value: Int): Int

    // Runs the action under a lock that its thread owns, like the mutex of a database connection.
    fun locked(action: () -> Unit)

    // Tells whether the calling thread owns that lock.
    fun owned(): Boolean

    // Counts a tick of a task that runs beside a blocking call.
    fun tick()

    // Waits a little, then tells whether no tick came meanwhile.
    fun steady(): Boolean

    // Sleeps until its thread is interrupted, then tells whether it was.
    fun sleepUntilInterrupted(): Boolean

    // Counts the names the client accepts, asking it for each from a blocking thread.
    fun scan(names: List<String>, @ClientCallback accept: (String) -> Boolean): Int
}

// Only the functions that block are marked, the others run on the program thread.
@ServerService(BlockingService::class)
class BlockingServerService {

    private val released = CountDownLatch(1)

    @Blocking
    override fun hold(): String {
        val released = released.await(5, TimeUnit.SECONDS)
        return if (released) Thread.currentThread().name else "never released"
    }

    override fun release() {
        released.countDown()
    }

    override fun threadName(): String = Thread.currentThread().name

    @Blocking
    override fun each(count: Int, action: (Int) -> Unit): String {
        repeat(count, action)
        return Thread.currentThread().name
    }

    @Blocking
    override fun weight(value: Int): Int = value * 10

    private var kept: ((Int) -> Int)? = null

    override fun keep(action: (Int) -> Int) {
        kept = action
    }

    @Blocking
    override fun runKept(value: Int): Int = lock.withLock { kept!!(value) }

    private val lock = ReentrantLock()

    @Blocking
    override fun locked(action: () -> Unit) = lock.withLock(action)

    @Blocking
    override fun owned(): Boolean = lock.isHeldByCurrentThread

    private val ticks = AtomicInteger()

    override fun tick() {
        ticks.incrementAndGet()
    }

    @Blocking
    override fun steady(): Boolean {
        val before = ticks.get()
        Thread.sleep(20)

        return ticks.get() == before
    }

    val sleeping = CountDownLatch(1)
    val interrupted = CountDownLatch(1)

    @Blocking
    override fun scan(names: List<String>, accept: (String) -> Boolean): Int = names.count(accept)

    @Blocking(interruptible = true)
    override fun sleepUntilInterrupted(): Boolean {
        sleeping.countDown()

        return try {
            Thread.sleep(5_000)
            false
        } catch (_: InterruptedException) {
            interrupted.countDown()
            true
        }
    }
}

@ServerEnvironment(BlockingServerService::class)
interface BlockingServerEnvironment

@ClientService(BlockingService::class)
class BlockingClientService

@ClientEnvironment(BlockingClientService::class)
interface BlockingClientEnvironment
