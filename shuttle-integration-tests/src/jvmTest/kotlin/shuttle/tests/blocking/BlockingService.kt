package shuttle.tests.blocking

import shuttle.annotation.Blocking
import shuttle.annotation.ClientCallback
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@Service(id = "test.BlockingService")
interface BlockingService {

    // Blocks until released, then gives the thread it ran on.
    fun hold(): String

    fun release()

    fun threadName(): String

    // Calls the action with each number below the count, then gives the thread it ran on.
    fun each(count: Int, action: (Int) -> Unit): String

    fun weight(value: Int): Int

    // Keeps the action, which a later blocking call runs.
    fun keep(action: (Int) -> Int)

    fun runKept(value: Int): Int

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
    override fun runKept(value: Int): Int = kept!!(value)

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
