package shuttle

import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ServerEnvironment
import shuttle.buffer.ShuttleBuffer
import shuttle.buffer.memory.memory
import shuttle.client.ShuttleClient
import shuttle.client.service.IntClientService
import shuttle.client.service.StringClientService
import shuttle.client.service.*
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
            val z = object : StringClientService.Provider {

                override fun get(key: StringClientService.Companion): StringClientService {
                    TODO("Not yet implemented")
                }
            }

            ShuttleClient(
                MyClientEnvironment,
                memory.source,
                memory.sink,
                debug = true
            ).use { client ->
                val test by client.programs.creating {
                    val x by Mutable("")
                    val v = Lowercase(x)

                    RemovePrefix()
                }

                client.lowercase("shuttle")
            }
        }
    }
}
