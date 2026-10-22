package shuttle

import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ServerEnvironment
import shuttle.buffer.ShuttleBuffer
import shuttle.buffer.memory.memory
import shuttle.client.ShuttleClient
import shuttle.client.service.IntClientService
import shuttle.client.service.NoSuchElementException
import shuttle.client.service.NullPointerException
import shuttle.client.service.StringClientService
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
                    Try {
                    }.Catch(NullPointerException) { throwable ->
                        var updatedThrowable by throwable
                        val x by NoSuchElementException(Literal("frfr"))

                        updatedThrowable = x

                        updatedThrowable
                        Throw(updatedThrowable)
                    }
                }
            }
        }
    }
}
