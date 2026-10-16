package shuttle

import kotlinx.coroutines.flow.Flow
import shuttle.buffer.ShuttleBuffer
import shuttle.buffer.memory.memory
import shuttle.client.ShuttleClient
import shuttle.client.adapter.ExportAdapter
import shuttle.client.adapter.ImportAdapter
import shuttle.client.dsl.reference.FlowReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.StringReference
import shuttle.client.function.FunctionFactory
import shuttle.client.proxy.ProxyApi
import shuttle.client.proxy.ShuttleClientProxy
import kotlin.jvm.JvmInline

class MyFunctions(factory: FunctionFactory) : ProxyApi

object MyClientProxy : ShuttleClientProxy<MyFunctions> {
    override fun createApi(factory: FunctionFactory): MyFunctions = MyFunctions(factory)
}

@JvmInline
value class InA(val myInt: Int) {

    class Import(val myInt: IntReference)

    companion object : ImportAdapter<InA, Import> {

        override fun ImportAdapter.DescriptorScope<Import>.describe() {
            property(Import::myInt)
        }

        override fun ImportAdapter.ConverterScope<InA>.convert() = Import(import(InA::myInt))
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

///////////////////////////////////////////////////////////////////////////
// Optional and flow
///////////////////////////////////////////////////////////////////////////

class User(val name: String, val age: Int, val tags: Flow<String>) {

    class Import(
        val name: StringReference,
        val age: IntReference,
        val tags: FlowReference<StringReference>
    )

    companion object : ImportAdapter<User, Import> {

        override fun ImportAdapter.DescriptorScope<Import>.describe() {
            property(Import::name)
            property(Import::age)
            property(Import::tags)
        }

        override fun ImportAdapter.ConverterScope<User>.convert() =
            Import(import(User::name), import(User::age), import(User::tags))
    }
}

class InB(
    val name: String?,
    val limit: Int?,
    val scores: Flow<Int>,
    val bonuses: Flow<Int?>,
    val users: Flow<User>
) {

    class Import(
        val name: OptionalReference<StringReference>,
        val limit: OptionalReference<IntReference>,
        val scores: FlowReference<IntReference>,
        val bonuses: FlowReference<OptionalReference<IntReference>>,
        val users: FlowReference<User.Import>
    )

    companion object : ImportAdapter<InB, Import> {

        override fun ImportAdapter.DescriptorScope<Import>.describe() {
            property(Import::name)
            property(Import::limit)
            property(Import::scores)
            property(Import::bonuses)
            property(Import::users)
        }

        override fun ImportAdapter.ConverterScope<InB>.convert() = Import(
            name = import(InB::name),
            limit = import(InB::limit),
            scores = import(InB::scores),
            bonuses = import(InB::bonuses),
            users = import(InB::users, User)
        )
    }
}

class OutB(val best: Int?, val count: Int) {

    class Export(val best: OptionalReference<IntReference>, val count: IntReference)

    companion object : ExportAdapter<Export, OutB> {

        override fun ExportAdapter.DescriptorScope<Export>.describe(): Export =
            Export(export(Export::best), export(Export::count))

        override fun ExportAdapter.ConverterScope.convert(export: Export) =
            OutB(export.best.value, export.count.value)
    }
}

class OutC(val scores: Flow<Int>, val bonuses: Flow<Int?>) {

    class Export(
        val scores: FlowReference<IntReference>,
        val bonuses: FlowReference<OptionalReference<IntReference>>
    )

    companion object : ExportAdapter<Export, OutC> {

        override fun ExportAdapter.DescriptorScope<Export>.describe(): Export =
            Export(export(Export::scores), export(Export::bonuses))

        override fun ExportAdapter.ConverterScope.convert(export: Export): OutC =
            OutC(export.scores.value, export.bonuses.value)
    }
}

class ShuttleTest {

    fun basicTest() {
        val memory = ShuttleBuffer.memory()
        val client = ShuttleClient(MyClientProxy, memory.source, memory.sink)

        val programA by client.programs.creating(InA, OutA) { myInput ->
            val x by If<IntReference>(Literal(0).Equals(Literal(0))) {
                Return(OutA(myInput.myInt))
            }.Else {
                Literal(0)
            }

            Return(OutA(myInput.myInt))
        }

        val programB by client.programs.creating {
        }
    }

    fun optionalAndFlowTest() {
        val memory = ShuttleBuffer.memory()
        val client = ShuttleClient(MyClientProxy, memory.source, memory.sink)

        val programC by client.programs.creating(InB, OutC) { input ->
            Return(OutC.Export(input.scores, input.bonuses))
        }

        val programB by client.programs.creating(InB, OutB) { input ->
            val limit by input.limit.OrElse(Literal(100))
            val nameLength by input.name.Map { it.Length }
            var best by Null.Int
            var count by Mutable(0)

            For(input.scores) { control, score ->
                If(score.LessThan(limit).Not()) {
                    control.Continue()
                }

                best = score
                count = count.Plus(Literal(1))
            }

            val outC = programC(input)

            For(outC.scores) { _, score ->
                count = count.Plus(score)
            }

            For(outC.bonuses) { control, bonus ->
                If(bonus.IsNull()) {
                    control.Continue()
                }

                count = count.Plus(bonus.OrThrow())
            }

            For(input.bonuses) { _, bonus ->
                count = count.Plus(bonus.OrElse(Literal(0)))
            }

            For(input.users) { _, user ->
                For(user.tags) { _, tag ->
                    count = count.Plus(tag.Length).Plus(user.age)
                }
            }

            Echo("Scores processed")
            Echo(best.ToString() + " is the best score")
            Return(OutB.Export(best.OrElse(nameLength), count))
        }
    }

    fun concurrencyTest() {
        val memory = ShuttleBuffer.memory()
        val client = ShuttleClient(MyClientProxy, memory.source, memory.sink)

        val programD by client.programs.creating(InA, OutA) { input ->
            var total by Mutable(0)

            val doubled = Async { input.myInt.Plus(input.myInt) }

            val job = Launch(supervised = true) {
                total = total.Plus(input.myInt)
            }

            For(Literal(0)..Literal(3)) { _, index ->
                Launch {
                    total = total.Plus(index)
                }
            }

            job.Join()

            If(job.IsCancelled()) {
                Echo("The supervised job failed")
            }

            Return(OutA(doubled.Await().Plus(total)))
        }
    }
}
