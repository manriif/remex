package shuttle

import kotlinx.coroutines.flow.Flow
import shuttle.buffer.ShuttleBuffer
import shuttle.buffer.memory.memory
import shuttle.client.ShuttleClient
import shuttle.client.adapter.ExportAdapter
import shuttle.client.adapter.ImportAdapter
import shuttle.client.dsl.flow.Catchable
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.FlowReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.client.function.FunctionFactory
import shuttle.client.program.ProgramBuilder
import shuttle.client.proxy.HasProxyApi
import shuttle.client.proxy.ProxyApi
import shuttle.client.proxy.ShuttleClientProxy
import shuttle.codec.Codec
import shuttle.function.FunctionConfiguration
import kotlin.jvm.JvmInline

class MyFunctions(factory: FunctionFactory) : ProxyApi {

    val scale by factory.creating(ScaleConfiguration, InA, OutA)
}

// A server function shared by the client and the server. It multiplies an Int.
object ScaleConfiguration : FunctionConfiguration<InA, OutA> {

    override val namespace: Short = 1
    override val identifier: Short = 0

    override val inputCodec: Codec<InA> = Codec(
        encoder = { value -> encodeInt(value.myInt) },
        decoder = { InA(decodeInt()) }
    )

    override val outputCodec: Codec<OutA> = Codec(
        encoder = { value -> encodeInt(value.myResult) },
        decoder = { OutA(decodeInt()) }
    )
}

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

///////////////////////////////////////////////////////////////////////////
// DSL tour
///////////////////////////////////////////////////////////////////////////

class InTour(
    val count: Int,
    val big: Long,
    val small: Short,
    val tiny: Byte,
    val ratio: Double,
    val factor: Float,
    val flag: Boolean,
    val letter: Char,
    val name: String,
    val payload: ByteArray,
    val nickname: String?,
    val scores: Flow<Int>,
    val bonuses: Flow<Int?>
) {

    class Import(
        val count: IntReference,
        val big: LongReference,
        val small: ShortReference,
        val tiny: ByteReference,
        val ratio: DoubleReference,
        val factor: FloatReference,
        val flag: BooleanReference,
        val letter: CharReference,
        val name: StringReference,
        val payload: ByteArrayReference,
        val nickname: OptionalReference<StringReference>,
        val scores: FlowReference<IntReference>,
        val bonuses: FlowReference<OptionalReference<IntReference>>
    )

    companion object : ImportAdapter<InTour, Import> {

        override fun ImportAdapter.DescriptorScope<Import>.describe() {
            property(Import::count)
            property(Import::big)
            property(Import::small)
            property(Import::tiny)
            property(Import::ratio)
            property(Import::factor)
            property(Import::flag)
            property(Import::letter)
            property(Import::name)
            property(Import::payload)
            property(Import::nickname)
            property(Import::scores)
            property(Import::bonuses)
        }

        override fun ImportAdapter.ConverterScope<InTour>.convert() = Import(
            count = import(InTour::count),
            big = import(InTour::big),
            small = import(InTour::small),
            tiny = import(InTour::tiny),
            ratio = import(InTour::ratio),
            factor = import(InTour::factor),
            flag = import(InTour::flag),
            letter = import(InTour::letter),
            name = import(InTour::name),
            payload = import(InTour::payload),
            nickname = import(InTour::nickname),
            scores = import(InTour::scores),
            bonuses = import(InTour::bonuses)
        )
    }
}

class OutTour(val total: Int, val title: String, val nickname: String?, val scores: Flow<Int>) {

    class Export(
        val total: IntReference,
        val title: StringReference,
        val nickname: OptionalReference<StringReference>,
        val scores: FlowReference<IntReference>
    )

    companion object : ExportAdapter<Export, OutTour> {

        override fun ExportAdapter.DescriptorScope<Export>.describe(): Export = Export(
            total = export(Export::total),
            title = export(Export::title),
            nickname = export(Export::nickname),
            scores = export(Export::scores)
        )

        override fun ExportAdapter.ConverterScope.convert(export: Export) = OutTour(
            total = export.total.value,
            title = export.title.value,
            nickname = export.nickname.value,
            scores = export.scores.value
        )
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
            val mutex = Mutex()

            val doubled = Async { input.myInt.Plus(input.myInt) }

            val job = Launch(supervised = true) {
                total = total.Plus(input.myInt)
            }

            For(Literal(0)..Literal(3)) { _, index ->
                val _ = Launch {
                    mutex.WithLock {
                        total = total.Plus(index)
                    }
                }
            }

            job.Join()

            val slow = Launch {
                Echo("This task may be cancelled before it ends")
            }

            slow.CancelAndJoin()

            mutex.Lock()
            total = total.Plus(Literal(1))
            mutex.Unlock()

            If(job.IsCancelled()) {
                Echo("The supervised job failed")
            }

            Return(OutA(doubled.Await().Plus(total)))
        }
    }

    // Walks through every part of the DSL in one program.
    fun dslTourTest() {
        val memory = ShuttleBuffer.memory()
        val client = ShuttleClient(MyClientProxy, memory.source, memory.sink)
        val kotlinLimit: Int? = null

        // A program without import nor export
        val announce by client.programs.creating {
            Echo("Tour started")
        }

        // A program with an import and no export
        val logCount by client.programs.creating(InA) { input ->
            Echo(Literal("Count is ") + input.myInt)
        }

        // TODO Flow emit in input variable
        val tour by client.programs.creating(InTour, OutTour) { input ->
            // Constants, literals and nulls
            val maxCount by Constant(100)
            val greeting by Constant("Hello")
            val pi by Literal(3.14) + Literal(4545)
            val missing by Null.Int
            val fromKotlin by Literal(kotlinLimit)

            // Mutable variables
            var total by Mutable(0)
            var label by Mutable("letters: ")
            var best by Null.Int

            // Arithmetic, bitwise operations and conversions
            val sum by input.count.Plus(Literal(1))
            val product by input.count.Times(input.small)
            val wide by input.big.Plus(input.count)
            val scaledRatio by input.ratio.Times(input.factor)
            val area by pi.Times(scaledRatio)
            val bits by input.count.And(Literal(0xFF)).Shl(Literal(2)).Xor(Literal(1))
            val inverted by input.count.Inv()
            val negative by input.count.UnaryMinus()
            val asLong by input.count.ToLong()
            val asChar by input.count.ToChar()
            val tinyAsInt by input.tiny.ToInt()
            val code by input.letter.Code
            val nextLetter by input.letter.Inc()

            // Comparisons and booleans
            val isBig by input.count.GreaterThan(maxCount)
            val isTen by input.count.Equals(Literal(10))
            val check by isBig.And(input.flag).Or(input.flag.Not())
            val inRange by (Literal(1)..Literal(5)).Contains(input.count)

            // Strings
            val title by Literal("Name: ") + input.name + " (" + input.count + ")"
            val startsWithA by input.name.StartsWith("a", ignoreCase = true)
            val greets by input.name.Contains(greeting)
            val endsWithZ by input.name.EndsWith("z")
            val noName by input.name.IsEmpty()
            val nameLength by input.name.Length
            val beforeGreeting by input.name.LessThan(greeting)
            val ratioText by input.ratio.ToString()

            // Byte arrays
            val payloadSize by input.payload.Size
            val hasPayload by input.payload.IsNotEmpty()

            // Optionals
            val nicknameLength by input.nickname.Map { it.Length }
            val displayName by input.nickname.OrElse(input.name)
            best = input.count

            If(input.nickname.IsNotNull()) {
                Echo(input.nickname.OrThrow())
            }

            // Conditions
            If(isBig) {
                Echo("Big")
            }.ElseIf(isTen) {
                Echo("Ten")
            }.Else {
                Echo("Small")
            }

            val bucket by If<IntReference>(isBig) {
                Literal(2)
            }.Else {
                Literal(1)
            }

            val kind by When<StringReference> {
                isBig { Literal("big") }
                isTen { Literal("ten") }
            }.Else {
                Literal("other")
            }

            // Loops
            For(Literal(1)..Literal(10)) { control, i ->
                If(i.Rem(Literal(2)).Equals(Literal(0))) {
                    control.Continue()
                }

                If(i.GreaterThan(Literal(7))) {
                    control.Break()
                }

                total = total.Plus(i)
            }

            For(Literal(10) DownTo Literal(0) Step Literal(2)) { _, i ->
                total = total.Minus(i)
            }

            For(Literal(0)..<Literal(3)) { _, i ->
                total = total.Plus(i)
            }

            For(Literal('a')..Literal('e')) { _, letter ->
                label = label + letter
            }

            While(total.LessThan(Literal(50))) { _ ->
                total = total.Plus(Literal(5))
            }

            DoWhile { _ ->
                total = total.Minus(Literal(1))
                While(total.GreaterThan(Literal(40)))
            }

            // Flows
            For(input.scores) { _, score ->
                total = total.Plus(score)
            }

            For(input.bonuses) { _, bonus ->
                total = total.Plus(bonus.OrElse(Literal(0)))
            }

            // Exceptions. Catch needs a Catchable, which has no public factory yet.
            Try {
                total = total.Div(input.count)
            }.Finally {
                Echo("Division done")
            }

            // Invocables
            announce()
            logCount(InA.Import(input.count))

            val scaled = api.scale(InA.Import(input.count))
            total = total.Plus(scaled.myResult)

            // Concurrency
            val mutex = Mutex()
            val doubled = Async { input.count.Times(Literal(2)) }

            val job = Launch(supervised = true) {
                mutex.WithLock {
                    total = total.Plus(Literal(1))
                }
            }

            job.Join()

            If(job.IsCancelled()) {
                Echo("The supervised job failed")
            }

            Launch { Echo("Cancelled soon") }.CancelAndJoin()

            mutex.Lock()
            total = total.Plus(doubled.Await())
            mutex.Unlock()

            // Runtime
            If(total.LessThan(Literal(0))) {
                Abort(Literal(1))
            }

            Echo(title)
            Echo(Literal("Best: ") + best + ", kind: " + kind + ", bucket: " + bucket)

            Return(OutTour.Export(total, title, input.nickname, input.scores))
        }
    }
}
