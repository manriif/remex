package shuttle

import shuttle.buffer.ShuttleBuffer
import shuttle.buffer.memory.memory
import shuttle.client.ShuttleClient
import shuttle.client.ShuttleClientProxy
import shuttle.client.function.ProxyApi
import shuttle.client.function.FunctionFactory
import shuttle.client.function.creating

class MyFunctions(factory: FunctionFactory) : ProxyApi {

    val test by factory.creating(0)
}

object MyClientProxy : ShuttleClientProxy<MyFunctions> {

    override fun registerFunctions(factory: FunctionFactory): MyFunctions = MyFunctions(factory)
}

class MyImports(val myValue: Int)
class MyExports(val myResult: Int)

class ShuttleTest {

    suspend fun basicTest() {
        val memory = ShuttleBuffer.memory()
        val client = ShuttleClient(MyClientProxy, memory.source, memory.sink)

        val program by client.programs.creating {
            val imports by imports()
            val z by Val(0)
        }

        val invocation = program(Unit)
        invocation.await()
    }
}