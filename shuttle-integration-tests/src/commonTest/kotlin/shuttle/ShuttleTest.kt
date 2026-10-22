package shuttle

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.produce
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ServerEnvironment
import shuttle.buffer.ShuttleBuffer
import shuttle.buffer.memory.memory
import shuttle.client.ShuttleClient
import shuttle.client.service.IntClientService
import shuttle.client.service.NoSuchElementException
import shuttle.client.service.NullPointerException
import shuttle.client.service.Replace
import shuttle.client.service.StringClientService
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test

@ClientEnvironment(
    IntClientService::class,
    StringClientService::class
)
interface MyClientEnvironment

@ServerEnvironment
interface MyServerEnvironment

class ShuttleTest {

    @Test
    fun test() {
        ShuttleBuffer.memory().use { memory ->
            ShuttleClient(
                MyClientEnvironment,
                memory.source,
                memory.sink,
                debug = true
            ).use { client ->
                val test by client.programs.creating {
                }
            }
        }
    }
}
