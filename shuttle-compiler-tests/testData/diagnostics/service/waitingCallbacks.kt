// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Blocking
import shuttle.annotation.ClientCallback
import shuttle.annotation.ServerService
import shuttle.annotation.Service

@Service(id = "test.WaitingService")
interface WaitingService {

    fun scan(names: List<String>, @ClientCallback accept: (String) -> Boolean): Int

    suspend fun ask(@ClientCallback accept: suspend (String) -> Boolean): Boolean

    fun each(count: Int, action: (Int) -> Unit)
}

// A callback that is not suspend waits for the client on a thread of its own, so the function
// taking one is @Blocking. A suspend callback and a server lambda wait for nothing.
@ServerService(WaitingService::class)
class WaitingServerService {

    override fun <!CALLBACK_NOT_BLOCKING!>scan<!>(names: List<String>, accept: (String) -> Boolean): Int =
        names.count(accept)

    override suspend fun ask(accept: suspend (String) -> Boolean): Boolean = accept("a")

    override fun each(count: Int, action: (Int) -> Unit) {
        repeat(count, action)
    }
}

@ServerService(WaitingService::class)
class BlockingServerService {

    @Blocking
    override fun scan(names: List<String>, accept: (String) -> Boolean): Int = names.count(accept)

    override suspend fun ask(accept: suspend (String) -> Boolean): Boolean = accept("a")

    override fun each(count: Int, action: (Int) -> Unit) {
        repeat(count, action)
    }
}

// Marking the class marks each function that may block.
@Blocking
@ServerService(WaitingService::class)
class BlockingClassServerService {

    override fun scan(names: List<String>, accept: (String) -> Boolean): Int = names.count(accept)

    override suspend fun ask(accept: suspend (String) -> Boolean): Boolean = accept("a")

    override fun each(count: Int, action: (Int) -> Unit) {
        repeat(count, action)
    }
}
