package shuttle

import shuttle.buffer.ShuttleBuffer
import shuttle.buffer.memory.memory
import shuttle.client.ShuttleClient
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.exception.Catchable
import shuttle.client.compiler.primitives.IntPrimitive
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

    class Imports(val myValue: Import<IntPrimitive>)

    companion object: ImportMapper<MyInput, Imports> {

        override fun ImportMapper.Scope<MyInput>.import(): Imports = Imports(
            myValue = import(MyInput::myValue)
        )
    }
}

@JvmInline
value class MyOutput(val myResult: Int) {

    class Exports(val myResult: Export<Int>)

    companion object: ExportMapper<Exports, MyOutput> {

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
            Try {
            }.Catch(catchable) { caught ->
                caught.Throw()
            }.Finally {

            }

            val myFalse by Val(false)
            var u by myFalse.not()

            u = myFalse

            for (i in 0..1) {

            }

            Do { loop ->
                If(myFalse) {
                    Do { nestedLoop ->
                        nestedLoop.Break()
                    }.While(evaluation)

                    loop.Break()
                }.Elif(!evaluation) {
                    Continue()
                }
            }.While(evaluation)

            While(evaluation) {
            }

            val a by myInput.myValue
            var b by Var(0)
            val c by Val(0)

            If(evaluation) {
                When {
                    Else {

                    }
                }
                b = a
            }.Elif(!evaluation) {
                b = c
            }.Else {
                b = c
            }

            When {
                evaluation {
                    When {
                        Else {

                        }
                    }
                }

                evaluation {

                }

                evaluation {

                }

                Else {

                }
            }

            MyOutput.Exports(a.export())
        }

        val invocation = program(MyInput(0))
        val myOutput = invocation.await()
    }
}