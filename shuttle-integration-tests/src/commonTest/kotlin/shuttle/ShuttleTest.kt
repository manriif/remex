package shuttle

import shuttle.buffer.ShuttleBuffer
import shuttle.buffer.memory.memory
import shuttle.client.ShuttleClient
import shuttle.client.compiler.controlflow.exception.Catchable
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.primitive.number.IntReference
import shuttle.client.compiler.reference.Reference
import shuttle.client.exports.Export
import shuttle.client.exports.ExportMapper
import shuttle.client.function.FunctionFactory
import shuttle.client.imports.Import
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

    class Imports(val myValue: Import<shuttle.client.compiler.primitive.number.IntReference>)

    companion object : ImportMapper<InA, Imports> {
        override fun ImportMapper.Scope<InA>.import(): Imports = Imports(import(InA::myValue))
    }
}

@JvmInline
value class OutA(val myResult: Int) {

    class Imports(val myResult: Import<shuttle.client.compiler.primitive.number.IntReference>)

    class Exports(val myResult: Export<Int>)

    companion object : ImportMapper<OutA, Imports>, ExportMapper<Exports, OutA> {
        override fun ImportMapper.Scope<OutA>.import(): Imports = Imports(import(OutA::myResult))

        override fun ExportMapper.Scope.export(export: Exports): OutA = OutA(export.myResult.value)
    }
}

@JvmInline
value class OutB(val myResult: Int) {

    class Exports(val myResult: Export<Int>)

    companion object : ExportMapper<Exports, OutB> {
        override fun ExportMapper.Scope.export(export: Exports): OutB = OutB(export.myResult.value)
    }
}

@JvmInline
value class InC(val myValue: InA) {

    class Imports(val myValue: Reference.Input<InA>)

    companion object : ImportMapper<InC, Imports> {
        override fun ImportMapper.Scope<InC>.import(): Imports = Imports(import(InC::myValue))
    }
}

@JvmInline
value class OutC(val myResult: OutB) {

    class Exports(val myResult: Export<OutB>)

    companion object : ExportMapper<Exports, OutC> {
        override fun ExportMapper.Scope.export(export: Exports): OutC = OutC(export.myResult.value)
    }
}

class ShuttleTest {

    fun basicTest() {
        val memory = ShuttleBuffer.memory()
        val client = ShuttleClient(MyClientProxy, memory.source, memory.sink)

        val programA by client.programs.creating(InA, OutA) { myInput ->
            val myValue by myInput.myValue
            OutA.Exports(myValue.Export())
        }

        val programB by client.programs.creating(OutA, OutB) { myInput ->
            val myResult by myInput.myResult
            OutB.Exports(myResult.Export())
        }

        val programC by client.programs.creating(InC, OutC) { myInput ->
            val aResult = programA(myInput.myValue)
            val bResult = programB(aResult)

            OutC.Exports(bResult.Export())
        }
    }
}