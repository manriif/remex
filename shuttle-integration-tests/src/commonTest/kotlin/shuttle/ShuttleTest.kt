package shuttle

import shuttle.buffer.ShuttleBuffer
import shuttle.buffer.memory.memory
import shuttle.client.ShuttleClient
import shuttle.client.compiler.primitive.number.IntReference
import shuttle.client.exports.ExportAdapter
import shuttle.client.function.FunctionFactory
import shuttle.client.imports.ImportAdapter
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

    companion object : ImportAdapter<InA, Imports> {

        override fun ImportAdapter.ConverterScope<InA>.convert() = Imports(import(InA::myValue))
    }
}

@JvmInline
value class OutA(val myResult: Int) {

    class Exports(val myResult: IntReference)

    companion object : ExportAdapter<Exports, OutA> {

        operator fun invoke(myResult: IntReference) = Exports(myResult)

        override fun ExportAdapter.DescriptorScope<Exports>.describe(): Exports =
            invoke(export(Exports::myResult))

        override fun ExportAdapter.ConverterScope.convert(export: Exports) =
            OutA(export.myResult.value)
    }
}

class ShuttleTest {

    fun basicTest() {
        val memory = ShuttleBuffer.memory()
        val client = ShuttleClient(MyClientProxy, memory.source, memory.sink)

        val programA by client.programs.creating(InA, OutA) builder@{ myInput ->
            val x by If<IntReference>(Literal(0).Equals(Literal(0))) {
                Return(OutA(myInput.myValue))
            }.Else {
                Literal(0)
            }

            Return(OutA(myInput.myValue))
        }

        val programB by client.programs.creating {

        }
    }
}