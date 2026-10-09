package shuttle

import shuttle.buffer.ShuttleBuffer
import shuttle.buffer.memory.memory
import shuttle.client.ShuttleClient
import shuttle.client.compiler.primitive.number.IntReference
import shuttle.client.exports.Export
import shuttle.client.exports.ExportMapper
import shuttle.client.function.FunctionFactory
import shuttle.client.imports.ImportMapper
import shuttle.client.proxy.ProxyApi
import shuttle.client.proxy.ShuttleClientProxy
import kotlin.jvm.JvmInline

class MyFunctions(factory: FunctionFactory) : ProxyApi

object MyClientProxy : ShuttleClientProxy<MyFunctions> {
    override fun registerFunctions(factory: FunctionFactory): MyFunctions = MyFunctions(factory)
}

@JvmInline
value class InA(val myValue: Int) {

    class Imports(val myValue: IntReference)

    companion object : ImportMapper<InA, Imports> {

        override fun ImportMapper.Scope<InA>.import(): Imports =
            Imports(import(InA::myValue))
    }
}

@JvmInline
value class OutA(val myResult: Int) {

    class Exports(val myResult: Export<Int>)

    companion object : ExportMapper<Exports, OutA> {

        override fun ExportMapper.PropertyScope<Exports, OutA>.associate() {
            associate(OutA::myResult, Exports::myResult)
        }

        override fun ExportMapper.ValueScope.transform(export: Exports) =
            OutA(export.myResult.value)
    }
}

class ShuttleTest {

    fun basicTest() {
        val memory = ShuttleBuffer.memory()
        val client = ShuttleClient(MyClientProxy, memory.source, memory.sink)

        val programA by client.programs.creating(InA, OutA) { myInput ->
            OutA.Exports(Export(myInput.myValue))
        }
    }
}