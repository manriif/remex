package shuttle.tests.stdlib

import shuttle.client.adapter.adapter
import shuttle.client.stdlib.dsl.Associate
import shuttle.client.stdlib.dsl.Check
import shuttle.client.stdlib.dsl.CheckNotNull
import shuttle.client.stdlib.dsl.CompareBy
import shuttle.client.stdlib.dsl.FilterNot
import shuttle.client.stdlib.dsl.FilterValues
import shuttle.client.stdlib.dsl.ForEach
import shuttle.client.stdlib.dsl.GetOrNull
import shuttle.client.stdlib.dsl.GetValue
import shuttle.client.stdlib.dsl.IsNotEmpty
import shuttle.client.stdlib.dsl.LastOrNull
import shuttle.client.stdlib.dsl.MapNotNull
import shuttle.client.stdlib.dsl.MapNotNullTo
import shuttle.client.stdlib.dsl.MaxByOrNull
import shuttle.client.stdlib.dsl.MinBy
import shuttle.client.stdlib.dsl.MinByOrNull
import shuttle.client.stdlib.dsl.MinWithOrNull
import shuttle.client.stdlib.dsl.NaturalOrder
import shuttle.client.stdlib.dsl.None
import shuttle.client.stdlib.dsl.Reduce
import shuttle.client.stdlib.dsl.ReduceIndexed
import shuttle.client.stdlib.dsl.ReduceRight
import shuttle.client.stdlib.dsl.Require
import shuttle.client.stdlib.dsl.RequireNotNull
import shuttle.client.stdlib.dsl.ReverseOrder
import shuttle.client.stdlib.dsl.SortedWith
import shuttle.client.stdlib.dsl.Sum
import shuttle.client.stdlib.dsl.ThenBy
import shuttle.client.stdlib.dsl.ThenDescending
import shuttle.client.stdlib.dsl.ToSet
import shuttle.client.stdlib.dsl.ToString
import shuttle.reference.IntReference
import shuttle.tests.roundTrip
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

// The collection, map and comparator functions programs call, against Kotlin's on the same data.
class CollectionFunctionsTest {

    @Test
    fun lists() = roundTrip { client ->
        val computed by client.programs.creating(Int.adapter, Results) { _ ->
            val l = ListOf(Literal(3), Literal(1), Literal(4), Literal(1), Literal(5))

            Results(
                ListOf(
                    l.Associate { Pair(it, it * Literal(2)) }.ToString(),
                    l.IsNotEmpty().ToString(), l.LastOrNull().ToString(),
                    l.MaxByOrNull { Literal(0) - it }.ToString(),
                    l.MinBy { Literal(0) - it }.ToString(),
                    l.MinWithOrNull(ReverseOrder()).ToString(), l.ToSet().ToString(),
                    ListOf(Literal(0.5), Literal(0.25)).Sum().ToString(),
                    ListOf(Literal(0.5f), Literal(0.25f)).Sum().ToString(),
                    ListOf(Literal(Long.MAX_VALUE), Literal(1L)).Sum().ToString(),
                    ListOf(Literal(30_000.toShort()), Literal(30_000.toShort())).Sum().ToString(),
                    ListOf(Literal(100.toByte()), Literal(100.toByte())).Sum().ToString()
                )
            )
        }

        val l = listOf(3, 1, 4, 1, 5)

        val expected = listOf(
            l.associate { it to it * 2 },
            l.isNotEmpty(), l.lastOrNull(),
            l.maxByOrNull { -it },
            l.minBy { -it },
            l.minWithOrNull(reverseOrder()), l.toSet(),
            listOf(0.5, 0.25).sum(),
            listOf(0.5f, 0.25f).sum(),
            listOf(Long.MAX_VALUE, 1L).sum(),
            listOf<Short>(30_000, 30_000).sum(),
            listOf<Byte>(100, 100).sum()
        )

        assertEquals(expected.map { it.toString() }, computed(0).values)
    }

    @Test
    fun maps() = roundTrip { client ->
        val computed by client.programs.creating(Int.adapter, Results) { _ ->
            val m = MapOf(
                Pair(Literal("a"), Literal(1)),
                Pair(Literal("b"), Literal(2)),
                Pair(Literal("c"), Literal(3))
            )

            val tens = ListOf(Literal(10), Literal(20))
            val smallest = m.MinBy { it.value }
            var sum by Literal(0)

            m.ForEach { sum += it.value }

            Results(
                ListOf(
                    m.FilterNot { it.value GreaterThan Literal(1) }.ToString(),
                    m.FilterValues { it GreaterThan Literal(1) }.ToString(),
                    m.IsNotEmpty().ToString(),
                    m.MapNotNull { tens.GetOrNull(it.value) }.ToString(),
                    m.MapNotNullTo(MutableListOf(Int.adapter)) { tens.GetOrNull(it.value) }
                        .ToString(),
                    m.MaxByOrNull { it.value }.ToString(),
                    smallest.key + Literal("=") + smallest.value.ToString(),
                    m.MinByOrNull { it.value }.ToString(),
                    m.None { it.value GreaterThan Literal(3) }.ToString(), sum.ToString()
                )
            )
        }

        val m = mapOf("a" to 1, "b" to 2, "c" to 3)
        val tens = listOf(10, 20)

        val expected = listOf(
            m.filterNot { it.value > 1 },
            m.filterValues { it > 1 },
            m.isNotEmpty(),
            m.mapNotNull { tens.getOrNull(it.value) },
            m.mapNotNullTo(mutableListOf()) { tens.getOrNull(it.value) },
            m.maxByOrNull { it.value }, m.minBy { it.value },
            m.minByOrNull { it.value },
            m.none { it.value > 3 }, m.values.sum()
        )

        assertEquals(expected.map { it.toString() }, computed(0).values)
    }

    @Test
    fun comparators() = roundTrip { client ->
        val computed by client.programs.creating(Int.adapter, Results) { _ ->
            val l = ListOf(Literal(3), Literal(1), Literal(4), Literal(1), Literal(5), Literal(2))
            val parity = CompareBy<IntReference> { it % Literal(2) }

            Results(
                ListOf(
                    l.SortedWith(parity.ThenBy { it }).ToString(),
                    l.SortedWith(parity ThenDescending NaturalOrder()).ToString()
                )
            )
        }

        val l = listOf(3, 1, 4, 1, 5, 2)

        val expected = listOf(
            l.sortedWith(compareBy<Int> { it % 2 }.thenBy { it }),
            l.sortedWith(compareBy<Int> { it % 2 } thenDescending naturalOrder())
        )

        assertEquals(expected.map { it.toString() }, computed(0).values)
    }

    // A failing function throws what Kotlin's throws, with the same message.
    @Test
    fun failures() = roundTrip { client ->
        val reduce by client.programs.creating(Int.adapter, Int.adapter) { _ ->
            MutableListOf(Int.adapter).Reduce { total, value -> total + value }
        }

        val reduceIndexed by client.programs.creating(Int.adapter, Int.adapter) { _ ->
            MutableListOf(Int.adapter).ReduceIndexed { _, total, value -> total + value }
        }

        val reduceRight by client.programs.creating(Int.adapter, Int.adapter) { _ ->
            MutableListOf(Int.adapter).ReduceRight { value, total -> total + value }
        }

        val reduceArray by client.programs.creating(Int.adapter, Int.adapter) { _ ->
            ArrayOf(Int.adapter).Reduce { total, value -> total + value }
        }

        val value by client.programs.creating(Int.adapter, Int.adapter) { _ ->
            MapOf(Pair(Literal("a"), Literal(1))).GetValue(Literal("x"))
        }

        val check by client.programs.creating(Int.adapter, Int.adapter) { input ->
            Check(input GreaterThan Literal(0)) { Literal("broken") }
            input
        }

        val require by client.programs.creating(Int.adapter, Int.adapter) { input ->
            Require(input GreaterThan Literal(0)) { Literal("wrong") }
            input
        }

        val checkNotNull by client.programs.creating(Int.adapter, Int.adapter) { _ ->
            CheckNotNull(Null(Int)) { Literal("missing") }
        }

        val requireNotNull by client.programs.creating(Int.adapter, Int.adapter) { _ ->
            RequireNotNull(Null(Int)) { Literal("absent") }
        }

        // The overloads without message give Kotlin's default one.
        val bareCheck by client.programs.creating(Int.adapter, Int.adapter) { input ->
            Check(input GreaterThan Literal(0))
            input
        }

        val bareRequire by client.programs.creating(Int.adapter, Int.adapter) { input ->
            Require(input GreaterThan Literal(0))
            input
        }

        val bareCheckNotNull by client.programs.creating(Int.adapter, Int.adapter) { _ ->
            CheckNotNull(Null(Int))
        }

        val bareRequireNotNull by client.programs.creating(Int.adapter, Int.adapter) { _ ->
            RequireNotNull(Null(Int))
        }

        same({ reduce(0) }) { emptyList<Int>().reduce { total, value -> total + value } }

        same({ reduceIndexed(0) }) {
            emptyList<Int>().reduceIndexed { _, total, value -> total + value }
        }

        same({ reduceRight(0) }) { emptyList<Int>().reduceRight { value, total -> total + value } }
        same({ reduceArray(0) }) { emptyArray<Int>().reduce { total, value -> total + value } }
        same({ value(0) }) { mapOf("a" to 1).getValue("x") }
        same({ check(0) }) { check(false) { "broken" } }
        same({ require(0) }) { require(false) { "wrong" } }
        same({ checkNotNull(0) }) { checkNotNull(null) { "missing" } }
        same({ requireNotNull(0) }) { requireNotNull(null) { "absent" } }
        same({ bareCheck(0) }) { check(false) }
        same({ bareRequire(0) }) { require(false) }
        same({ bareCheckNotNull(0) }) { checkNotNull(null) }
        same({ bareRequireNotNull(0) }) { requireNotNull(null) }
    }

    // The program fails with the class and the message the Kotlin block fails with.
    private suspend fun same(program: suspend () -> Any?, kotlin: () -> Any?) {
        val expected = assertNotNull(failure { kotlin() })
        val actual = assertNotNull(failure { program() }, "${expected::class} expected")

        assertEquals(expected::class, actual::class)
        assertEquals(expected.message, actual.message)
    }

    private suspend fun failure(block: suspend () -> Any?): Throwable? = try {
        val _ = block()
        null
    } catch (cause: Exception) {
        cause
    }
}
