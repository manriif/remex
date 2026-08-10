package shuttle

import shuttle.buffer.ShuttleBuffer
import shuttle.buffer.memory.memory
import shuttle.client.ShuttleClient
import shuttle.client.ShuttleClientContext
import shuttle.client.programming
import shuttle.client.function.FunctionFactory
import shuttle.client.function.creating

class MyFunctions(factory: FunctionFactory) {

    val test by factory.creating(0)
}

object MyClientContext: ShuttleClientContext<MyFunctions> {

    override fun registerFunctions(factory: FunctionFactory): MyFunctions {

    }
}

class ShuttleTest {

    suspend fun basicTest() {
        val memory = ShuttleBuffer.memory()
        val client = ShuttleClient(MyClientContext, memory.source, memory.sink)

        val program = client.programming {
            functions.test
        }

        val execution = program.execute(Unit)
        execution.await()
    }
}