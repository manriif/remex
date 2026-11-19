package shuttle.tests.objects

import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.server.ShuttleServer
import shuttle.tests.objects.dsl.Code
import shuttle.tests.objects.dsl.Describe
import shuttle.tests.objects.dsl.DescribeBind
import shuttle.tests.objects.dsl.DescribeEncoding
import shuttle.tests.objects.dsl.DescribePrefix
import shuttle.tests.objects.dsl.DescribeReadWrite
import shuttle.tests.objects.dsl.Is
import shuttle.tests.objects.dsl.Literal
import shuttle.tests.objects.dsl.Mode
import shuttle.tests.objects.dsl.Named
import shuttle.tests.objects.dsl.Number
import shuttle.tests.objects.dsl.Outcome
import shuttle.tests.objects.dsl.Signal
import shuttle.tests.objects.dsl.Stopped
import shuttle.tests.objects.dsl.Strongest
import shuttle.tests.objects.dsl.ValueEncoding
import shuttle.tests.objects.dsl.When
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import shuttle.client.stdlib.dsl.None

class ResultTest {

    // A sealed hierarchy of objects crosses as the position of its object, both ways.
    @Test
    fun directCalls() = results { client ->
        assertSame(ResultCode.ERROR.RETRY, client.code(513))
        assertSame(ResultCode.ERROR, client.code(1))
        assertEquals("TIMEOUT", client.describe(ResultCode.BUSY.TIMEOUT))
        assertSame(ResultCode.BUSY, client.outcome(5).code)
    }

    // Is takes what its value stands for, like Kotlin's is: a companion its whole class.
    @Test
    fun isChecks() = results { client ->
        val checks by client.programs.creating(Int.adapter, String.adapter) { value ->
            val code by Code(value)

            val error by If(code Is ResultCode.ERROR) { Literal("error") }.Else { Literal("-") }
            val retry by If(code Is ResultCode.ERROR.RETRY) { Literal("retry") }
                .Else { Literal("-") }

            val primary by If(code Equals Literal(ResultCode.ERROR)) { Literal("primary") }
                .Else { Literal("-") }

            Return(error + Literal(",") + retry + Literal(",") + primary)
        }

        assertEquals("error,-,primary", checks(1))
        assertEquals("error,retry,-", checks(513))
        assertEquals("-,-,-", checks(5))
    }

    // A when jumps by the object: Equals takes the value, Is what it stands for.
    @Test
    fun subjectWhen() = results { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { value ->
            val code by Code(value)

            val label by When(code) {
                Equals(ResultCode.ERROR) { Literal("primary error") }
                Is(ResultCode.ERROR) { Literal("extended error") }
                Is(ResultCode.BUSY, ResultCode.OK) { code.ToString() }
            }.Else {
                Literal("other")
            }

            Return(label + Literal(" ") + code.Number.ToString() + Literal(" ") + Describe(code))
        }

        assertEquals("primary error 1 ERROR", labels(1))
        assertEquals("extended error 769 SNAPSHOT", labels(769))
        assertEquals("TIMEOUT 773 TIMEOUT", labels(773))
        assertEquals("OK 0 OK", labels(0))
    }

    // A model field holds an object like a function result does.
    @Test
    fun modelField() = results { client ->
        val field by client.programs.creating(Int.adapter, String.adapter) { value ->
            val outcome by Outcome(value)
            val busy by If(outcome.code Is ResultCode.BUSY) { outcome.message }.Else { Literal("") }

            Return(busy)
        }

        assertEquals("code 773", field(773))
        assertEquals("", field(1))
    }

    // Two hierarchies in one service, each with its own When.
    @Test
    fun twoHierarchies() = results { client ->
        val modes by client.programs.creating(Int.adapter, String.adapter) { value ->
            val mode by Mode(Code(value))

            val label by When(mode) {
                Is(Mode.Read) { Literal("read") }
            }.Else {
                Literal("write")
            }

            Return(label)
        }

        assertEquals("read", modes(5))
        assertEquals("write", modes(0))
    }

    // A branch In tests the object in its place, like Kotlin's in, so an earlier one wins.
    @Test
    fun subjectIn() = results { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { value ->
            val code by Code(value)
            val waiting by ListOf(Literal(ResultCode.BUSY.TIMEOUT))

            val label by When(code) {
                In(waiting) { Literal("waiting") }
                Is(ResultCode.BUSY, ResultCode.OK) { Literal("fine") }
            }.Else {
                Literal("other")
            }

            Return(label)
        }

        val signals by client.programs.creating(Int.adapter, String.adapter) { code ->
            val signal by Signal(code)
            val stops by ListOf(Literal(Signal.Stop))

            val label by When(signal) {
                In(stops) { Literal("stop") }
            }.Else {
                Literal("go")
            }

            Return(label)
        }

        assertEquals("waiting", labels(773))
        assertEquals("fine", labels(5))
        assertEquals("fine", labels(0))
        assertEquals("other", labels(1))
        assertEquals("stop", signals(15))
        assertEquals("go", signals(9))
        assertEquals("go", signals(1))
    }

    // A hierarchy a composite maps crosses as its code, with the same narrowing.
    @Test
    fun mappedHierarchy() = results { client ->
        assertSame(Signal.Stop.Kill, client.signal(9))

        val signals by client.programs.creating(Int.adapter, String.adapter) { code ->
            val signal by Signal(code)

            val label by When(signal) {
                Equals(Signal.Stop) { Literal("stop") }
                Is(Signal.Stop) { Literal("stopped") }
            }.Else {
                Literal("other")
            }

            val stopping by If(signal Is Signal.Stop) { Literal("yes") }.Else { Literal("no") }
            val hangup by If(signal Equals Literal(Signal.Hangup)) { Literal("!") }
                .Else { Literal("") }

            Return(label + Literal(" ") + stopping + hangup)
        }

        assertEquals("stop yes", signals(15))
        assertEquals("stopped yes", signals(9))
        assertEquals("other no!", signals(1))
    }

    // A subtype of a composite crosses through its mapper, and fills what takes the composite,
    // like Kotlin.
    @Test
    fun compositeSubtypes() = results { client ->
        assertSame(Signal.Stop.Kill, client.strongest())
        assertEquals("Kill", client.stopped(Signal.Stop.Kill))

        val names by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val kill = Literal(Signal.Stop.Kill)
            val strongest by Strongest()

            Return(Stopped(kill) + Named(kill) + Named(strongest) + Stopped(strongest))
        }

        assertEquals("KillKillKillKill", names(0))
    }

    // A subtype of a hierarchy of objects crosses as the objects of its root, and fills what
    // takes the root, through any of its sealed supertypes.
    @Test
    fun sealedObjectSubtypes() = results { client ->
        assertSame(Encoding.Utf8, client.valueEncoding())
        assertEquals("None", client.describeReadWrite(Prefix.None))
        assertEquals("Utf16", client.describeBind(Encoding.Utf16))

        val described by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val none = Literal(Prefix.None)
            val utf16 = Literal(Encoding.Utf16)
            val value by ValueEncoding()
            val utf8 by If(value Is Encoding.Utf8) { Literal("!") }.Else { Literal("?") }

            Return(
                DescribePrefix(none) + DescribeReadWrite(none) + DescribeEncoding(utf16) +
                        DescribeBind(utf16) + DescribeEncoding(value) + utf8
            )
        }

        assertEquals("NoneNoneUtf16Utf16Utf8!", described(0))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun results(block: suspend (ShuttleClient<ResultClientEnvironment>) -> Unit) =
        runTest {
            val transport = MemoryTransport()
            val server = ShuttleServer(ResultServerEnvironment(), transport)
            val client = ShuttleClient(ResultClientEnvironment(), transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
