package shuttle

import kotlinx.coroutines.test.runTest
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ServerEnvironment
import shuttle.buffer.ShuttleBuffer
import shuttle.buffer.memory.memory
import shuttle.client.ShuttleClient
import shuttle.client.service.IntClientService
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
    fun test() = runTest {
        val memory = ShuttleBuffer.memory()
        val client = ShuttleClient(MyClientEnvironment, memory.source, memory.sink, debug = true)

        val myProgram by client.programs.creating {

        }

        //println(myProgram.toString())
        client.close()
        memory.close()
    }
}
