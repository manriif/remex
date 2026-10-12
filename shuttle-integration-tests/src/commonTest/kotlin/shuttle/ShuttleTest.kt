package shuttle

import shuttle.buffer.ShuttleBuffer
import shuttle.buffer.memory.memory
import shuttle.client.ShuttleClient
import shuttle.client.dsl.reference.IntReference
import shuttle.client.adapter.ExportAdapter
import shuttle.client.function.FunctionFactory
import shuttle.client.adapter.ImportAdapter
import shuttle.client.proxy.ProxyApi
import shuttle.client.proxy.ShuttleClientProxy
import kotlin.jvm.JvmInline

class MyFunctions(factory: FunctionFactory) : ProxyApi

object MyClientProxy : ShuttleClientProxy<MyFunctions> {
    override fun createApi(factory: FunctionFactory): MyFunctions = MyFunctions(factory)
}

@JvmInline
value class InA(val myValue: Int) {

    class Import(val myValue: IntReference)

    companion object : ImportAdapter<InA, Import> {

        override fun ImportAdapter.DescriptorScope<Import>.describe() {
            property(Import::myValue)
        }

        override fun ImportAdapter.ConverterScope<InA>.convert() = Import(import(InA::myValue))
    }
}

@JvmInline
value class OutA(val myResult: Int) {

    class Export(val myResult: IntReference)

    companion object : ExportAdapter<Export, OutA> {

        operator fun invoke(myResult: IntReference) = Export(myResult)

        override fun ExportAdapter.DescriptorScope<Export>.describe(): Export =
            Export(export(Export::myResult))

        override fun ExportAdapter.ConverterScope.convert(export: Export) =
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