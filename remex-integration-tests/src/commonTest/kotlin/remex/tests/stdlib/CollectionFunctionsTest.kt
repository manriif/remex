/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.tests.stdlib

import remex.client.adapter.adapter
import remex.client.stdlib.dsl.Associate
import remex.client.stdlib.dsl.Average
import remex.client.stdlib.dsl.Check
import remex.client.stdlib.dsl.CheckNotNull
import remex.client.stdlib.dsl.CompareBy
import remex.client.stdlib.dsl.FilterNot
import remex.client.stdlib.dsl.FilterValues
import remex.client.stdlib.dsl.ForEach
import remex.client.stdlib.dsl.GetOrNull
import remex.client.stdlib.dsl.GetValue
import remex.client.stdlib.dsl.IsNotEmpty
import remex.client.stdlib.dsl.JoinToString
import remex.client.stdlib.dsl.LastOrNull
import remex.client.stdlib.dsl.Map
import remex.client.stdlib.dsl.MapNotNull
import remex.client.stdlib.dsl.MapNotNullTo
import remex.client.stdlib.dsl.MaxByOrNull
import remex.client.stdlib.dsl.MinBy
import remex.client.stdlib.dsl.MinByOrNull
import remex.client.stdlib.dsl.MinWithOrNull
import remex.client.stdlib.dsl.NaturalOrder
import remex.client.stdlib.dsl.None
import remex.client.stdlib.dsl.Reduce
import remex.client.stdlib.dsl.ReduceIndexed
import remex.client.stdlib.dsl.ReduceRight
import remex.client.stdlib.dsl.Require
import remex.client.stdlib.dsl.RequireNotNull
import remex.client.stdlib.dsl.ReverseOrder
import remex.client.stdlib.dsl.SortedWith
import remex.client.stdlib.dsl.Sum
import remex.client.stdlib.dsl.SumOf
import remex.client.stdlib.dsl.ThenBy
import remex.client.stdlib.dsl.ThenDescending
import remex.client.stdlib.dsl.ToCollection
import remex.client.stdlib.dsl.ToSet
import remex.reference.IntReference
import remex.tests.roundTrip
import kotlin.coroutines.cancellation.CancellationException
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
                    l.Associate { Pair(it + Literal(1), it * Literal(2)) }.ToString(),
                    l.IsNotEmpty().ToString(), l.LastOrNull().ToString(),
                    l.MaxByOrNull { Literal(0) - it }.ToString(),
                    l.MinBy { Literal(0) - it }.ToString(),
                    l.MinWithOrNull(ReverseOrder()).ToString(), l.ToSet().ToString(),
                    ListOf(Literal(0.5), Literal(0.25)).Sum().ToString(),
                    ListOf(Literal(1e8f), Literal(1f), Literal(-1e8f)).Sum().ToString(),
                    ListOf(Literal(Long.MAX_VALUE), Literal(1L)).Sum().ToString(),
                    ListOf(Literal(30_000.toShort()), Literal(30_000.toShort())).Sum().ToString(),
                    ListOf(Literal(100.toByte()), Literal(100.toByte())).Sum().ToString(),
                    MutableListOf(Long.adapter).Sum().ToString(),
                    l.SumOf { it * Literal(2) }.ToString(), l.Average().ToString(),
                    MutableListOf(Int.adapter).Average().ToString(),
                    l.ToCollection(MutableSetOf(Int.adapter)).ToString()
                )
            )
        }

        val l = listOf(3, 1, 4, 1, 5)

        val expected = listOf(
            l.associate { it + 1 to it * 2 },
            l.isNotEmpty(), l.lastOrNull(),
            l.maxByOrNull { -it },
            l.minBy { -it },
            l.minWithOrNull(reverseOrder()), l.toSet(),
            listOf(0.5, 0.25).sum(),
            listOf(1e8f, 1f, -1e8f).sum(),
            listOf(Long.MAX_VALUE, 1L).sum(),
            listOf<Short>(30_000, 30_000).sum(),
            listOf<Byte>(100, 100).sum(),
            emptyList<Long>().sum(),
            l.sumOf { it * 2 }, l.average(),
            emptyList<Int>().average(),
            l.toCollection(mutableSetOf())
        )

        assertEquals(expected.map { it.toString() }, computed(0).values)
    }

    // The server writes builtins, the program any other element, both like Kotlin.
    @Test
    fun texts() = roundTrip { client ->
        val computed by client.programs.creating(Int.adapter, Results) { _ ->
            val l = ListOf(Literal(3), Literal(1), Literal(4))
            val words = SetOf(Literal("a"), Literal("b"))
            val pairs = ListOf(Pair(Literal(1), Literal("x")), Pair(Literal(2), Literal("y")))
            val nullable = ListOf(Literal(0), Literal(5)).Map { l.GetOrNull(it) }
            val m = MapOf(Pair(Literal("a"), Literal(1)), Pair(Literal("b"), Literal(2)))
            val nested = MapOf(Pair(Literal('k'), ListOf(Literal(1.5), Literal(2.0))))
            val empty = MutableListOf(Int.adapter)
            var calls by 0

            val limited by l.JoinToString(limit = Literal(2), truncated = Literal("~")) {
                calls++
                (it * Literal(10)).ToString()
            }

            Results(
                ListOf(
                    l.JoinToString(), l.JoinToString("|", "<", ">"),
                    l.JoinToString(limit = Literal(0)), l.JoinToString(limit = Literal(3)),
                    l.JoinToString(limit = Literal(-1)), limited, calls.ToString(),
                    pairs.JoinToString(limit = Literal(1)), pairs.ToString(),
                    words.ToString(), words.JoinToString("+"),
                    nullable.ToString(), nullable.JoinToString(),
                    m.ToString(), nested.ToString(),
                    empty.ToString(), empty.JoinToString(limit = Literal(0))
                )
            )
        }

        val l = listOf(3, 1, 4)
        val words = setOf("a", "b")
        val pairs = listOf(1 to "x", 2 to "y")
        val nullable = listOf(0, 5).map { l.getOrNull(it) }
        val nested = mapOf('k' to listOf(1.5, 2.0))
        var calls = 0

        val limited = l.joinToString(limit = 2, truncated = "~") {
            calls++
            (it * 10).toString()
        }

        val expected = listOf(
            l.joinToString(), l.joinToString("|", "<", ">"),
            l.joinToString(limit = 0), l.joinToString(limit = 3),
            l.joinToString(limit = -1), limited, calls,
            pairs.joinToString(limit = 1), pairs,
            words, words.joinToString("+"),
            nullable, nullable.joinToString(),
            mapOf("a" to 1, "b" to 2), nested,
            emptyList<Int>(), emptyList<Int>().joinToString(limit = 0)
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
            MutableListOf(Int.adapter).Reduce { total, value ->
                total + value
            }
        }

        val reduceIndexed by client.programs.creating(Int.adapter, Int.adapter) { _ ->
            MutableListOf(Int.adapter).ReduceIndexed { _, total, value ->
                total + value
            }
        }

        val reduceRight by client.programs.creating(Int.adapter, Int.adapter) { _ ->
            MutableListOf(Int.adapter).ReduceRight { value, total ->
                total + value
            }
        }

        val reduceArray by client.programs.creating(Int.adapter, Int.adapter) { _ ->
            ArrayOf(Int.adapter).Reduce { total, value ->
                total + value
            }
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

        same({ reduce(0) }) { emptyList<Int>().reduce { total, value ->
            total + value
        } }

        same({ reduceIndexed(0) }) {
            emptyList<Int>().reduceIndexed { _, total, value ->
                total + value
            }
        }

        same({ reduceRight(0) }) { emptyList<Int>().reduceRight { value, total ->
            total + value
        } }
        same({ reduceArray(0) }) { emptyArray<Int>().reduce { total, value ->
            total + value
        } }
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
    } catch (cause: CancellationException) {
        throw cause
    } catch (cause: Exception) {
        cause
    }
}
