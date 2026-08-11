package shuttle

import kotlinx.coroutines.flow.asFlow
import shuttle.buffer.ShuttleBuffer
import shuttle.buffer.memory.memory
import shuttle.client.ShuttleClient
import shuttle.client.ShuttleClientContext
import shuttle.client.function.FunctionFactory
import shuttle.client.function.creating

class MyFunctions(factory: FunctionFactory) {

    val test by factory.creating(0)
}

object MyClientContext : ShuttleClientContext<MyFunctions> {

    override fun registerFunctions(factory: FunctionFactory): MyFunctions = MyFunctions(factory)
}

class MyImports(val myValue: Int)
class MyExports(val myResult: Int)

class ShuttleTest {

    suspend fun basicTest() {
        val z = arrayOf(0, 1, 1).asFlow()

        val memory = ShuttleBuffer.memory()
        val client = ShuttleClient(MyClientContext, memory.source, memory.sink)

        val program by client.programs.creating() {
            functions.test
        }

        val execution = program.execute(Unit)
        execution.await()
    }
}