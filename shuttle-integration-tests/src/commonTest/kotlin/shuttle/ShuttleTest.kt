package shuttle

import shuttle.buffer.ShuttleBuffer
import shuttle.buffer.memory.memory
import shuttle.client.ShuttleClient
import shuttle.client.compiler.controlflow.exception.Catchable
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.number.IntReference
import shuttle.client.exports.Export
import shuttle.client.exports.ExportMapper
import shuttle.client.function.FunctionFactory
import shuttle.client.imports.Import
import shuttle.client.imports.ImportMapper
import shuttle.client.proxy.ProxyApi
import shuttle.client.proxy.ShuttleClientProxy
import kotlin.jvm.JvmInline

class MyFunctions(factory: FunctionFactory) : ProxyApi {
}

object MyClientProxy : ShuttleClientProxy<MyFunctions> {

    override fun registerFunctions(factory: FunctionFactory): MyFunctions = MyFunctions(factory)
}

@JvmInline
value class MyInput(val myValue: Int) {

    class Imports(val myValue: Import<IntReference>)

    companion object : ImportMapper<MyInput, Imports> {

        override fun ImportMapper.Scope<MyInput>.import(): Imports = Imports(
            myValue = import(MyInput::myValue)
        )
    }
}

@JvmInline
value class MyOutput(val myResult: Int) {

    class Exports(val myResult: Export<Int>)

    companion object : ExportMapper<Exports, MyOutput> {

        override fun ExportMapper.Scope.export(export: Exports): MyOutput = MyOutput(
            myResult = export.myResult.value
        )
    }
}

class ShuttleTest {

    suspend fun basicTest(
        catchable: Catchable,
        evaluation: Evaluation
    ) {
        val memory = ShuttleBuffer.memory()
        val client = ShuttleClient(MyClientProxy, memory.source, memory.sink)

        val program by client.programs.creating(MyInput, MyOutput) { myInput ->
            val zz by Try {
                Literal(false)
            }.Catch(catchable) { caught ->
                caught.Throw()
                Literal(false)
            }.Finally {

            }

            If(evaluation) {

            }.Elif(evaluation) {

            }

            val myFalse by Constant(false)
            var u by !myFalse
            val x by Literal(false)
            val b0 by Mutable(0.toByte())
            val b1 by Mutable(100)
            val range = b0.ToInt()..<b1

            val w by Mutable(0.toByte())


            val aaa by Literal(0)
            val ddd by Literal(3)

            val rgioelrhgil = aaa + ddd

            var index by Literal(0)

            For(Literal(0.toByte())..Literal(100.toByte())) { a, b ->
                If (Literal(false)) {
                    b
                }
            }

            Do { loop ->
                If(myFalse) {
                    Do { nestedLoop ->
                        nestedLoop.Break()
                    }.While(evaluation)

                    loop.Break()
                }.Elif(!evaluation) {
                    loop.Continue()
                }
            }.While(evaluation)

            While(evaluation) {
            }

            val a by myInput.myValue
            var b by Mutable(0)
            val c by Constant(0)

            For(a..b) { a, b ->
                b
            }

            val z = If(evaluation) {
                When {
                    evaluation {

                    }
                }

                b = a
            }.Elif(!evaluation) {
                b = c
            }.Else {
                b = c
            }

            val test by If(evaluation) {
                Literal(false)
            }.Elif(!evaluation) {
                Literal(true)
            }.Else {
                Literal(true)
            }

            val test2 by When {
                evaluation {
                    Literal(false)
                }

                evaluation {
                    Literal(true)
                }
            }.Else {
                Literal(false)
            }

            MyOutput.Exports(a.Export())
        }

        val invocation = program(MyInput(0))
        val myOutput = invocation.await()
    }
}