package shuttle.tests.enumeration

import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.client.dsl.Literal
import shuttle.client.dsl.Name
import shuttle.client.stdlib.dsl.InWholeSeconds
import shuttle.server.ShuttleServer
import shuttle.tests.enumeration.dsl.Accept
import shuttle.tests.enumeration.dsl.Choose
import shuttle.tests.enumeration.dsl.LevelRefused
import shuttle.tests.enumeration.dsl.Levels
import shuttle.tests.enumeration.dsl.Next
import shuttle.tests.enumeration.dsl.Report
import shuttle.tests.enumeration.dsl.Weight
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.seconds

class EnumTest {

    // An enum crosses as itself in direct calls, nullable, in a list and in a model.
    @Test
    fun direct() = enums { client ->
        assertEquals(Level.High, client.next(Level.Medium))
        assertEquals(Level.Low, client.next(Level.High))
        assertEquals("none", client.describe(null))
        assertEquals("Medium", client.describe(Level.Medium))
        assertEquals(Level.entries, client.levels())
        assertEquals(30, client.weight(Level.High))

        val report = client.report(Level.Low)

        assertEquals(Level.Low, report.level)
        assertEquals(Level.entries, report.all)
        assertEquals(null, report.missing)
    }

    // Programs write entries, compare them and branch on them, like a when without subject.
    @Test
    fun programs() = enums { client ->
        val grade by client.programs.creating(Int.adapter, Graded) { _ ->
            val level by Next(Literal(Level.Low))

            val label by When {
                (level Is Level.Medium) { Literal("medium") }
                (level Is Level.High) { Literal("high") }
            }.Else {
                Literal("low")
            }

            Return(Graded(level, label + level.Ordinal.ToString() + level.Weight().ToString()))
        }

        val graded = grade(0)

        assertEquals(Level.Medium, graded.level)
        assertEquals("medium120", graded.label)
    }

    // A when on the enum jumps by its entry, entries sharing a branch like Kotlin's A, B ->.
    @Test
    fun subjectWhen() = enums { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { _ ->
            var text by ""

            For(Levels()) { _, level ->
                val label by When(level) {
                    Is(Level.Low, Level.Medium) { level.Name }
                }.Else {
                    Literal("top")
                }

                text = text + label + Literal(",")
            }

            Return(text)
        }

        assertEquals("Low,Medium,top,", labels(0))
    }

    // A when on a null enum takes its else branch, like one on a null sealed value.
    @Test
    fun nullableWhen() = enums { client ->
        val described by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val report by Report(Literal(Level.Medium))

            val missing by When(report.missing) {
                Is(Level.Low) { Literal("low") }
            }.Else {
                Literal("none")
            }

            val present by When(report.level) {
                Is(Level.Medium) { Literal("medium") }
            }.Else {
                Literal("other")
            }

            Return(missing + "/" + present)
        }

        assertEquals("none/medium", described(0))
    }

    // A branch In tests the entry in its place, like Kotlin's in, so an earlier one wins.
    @Test
    fun subjectIn() = enums { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val allowed by ListOf(Literal(Level.Medium), Literal(Level.High))
            var text by ""

            For(Levels()) { _, level ->
                val label by When(level) {
                    Is(Level.High) { Literal("high") }
                    In(allowed) { Literal("allowed") }
                    Is(Level.Medium, Level.Low) { Literal("low") }
                }.Else {
                    Literal("none")
                }

                text = text + label + Literal(",")
            }

            Return(text)
        }

        assertEquals("low,allowed,high,", labels(0))
    }

    // A lambda takes an enum and gives one back.
    @Test
    fun lambdaResult() = enums { client ->
        val chosen by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val levels by Choose { level ->
                val chosen by When(level) {
                    Is(Level.High) { Literal(Level.Low) }
                }.Else {
                    level
                }

                chosen
            }

            Return(levels.ToString())
        }

        assertEquals("[Low, Medium, Low]", chosen(0))
    }

    // A fault holds an enum, read back by a direct call and by a program catching it.
    @Test
    fun faultField() = enums { client ->
        val failure = assertFailsWith<LevelRefusedException> { client.accept(Level.High) }

        assertEquals(Level.High, failure.level)
        assertEquals(3.seconds, failure.retry)
        assertEquals("too high", failure.message)

        val caught by client.programs.creating(Int.adapter, String.adapter) { _ ->
            var label by "none"

            Try<Unit> {
                val _ = Accept(Literal(Level.High))
            }.Catch(LevelRefused) { throwable ->
                val error by throwable
                label = error.data.level.Name + Literal(" ") + error.data.message +
                        Literal(" ") + error.data.retry.InWholeSeconds.ToString()
            }

            Return(label)
        }

        assertEquals("High too high 3", caught(0))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun enums(block: suspend (ShuttleClient<EnumClientEnvironment>) -> Unit) = runTest {
        val transport = MemoryTransport()
        val server = ShuttleServer(EnumServerEnvironment(EnumServerService()), transport)
        val client = ShuttleClient(EnumClientEnvironment(), transport)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
