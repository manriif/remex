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
import remex.client.stdlib.dsl.All
import remex.client.stdlib.dsl.Any
import remex.client.stdlib.dsl.AsFlow
import remex.client.stdlib.dsl.AsList
import remex.client.stdlib.dsl.Associate
import remex.client.stdlib.dsl.AssociateBy
import remex.client.stdlib.dsl.AssociateByTo
import remex.client.stdlib.dsl.AssociateTo
import remex.client.stdlib.dsl.AssociateWith
import remex.client.stdlib.dsl.AssociateWithTo
import remex.client.stdlib.dsl.Average
import remex.client.stdlib.dsl.Chunked
import remex.client.stdlib.dsl.Contains
import remex.client.stdlib.dsl.ContentEquals
import remex.client.stdlib.dsl.ContentToString
import remex.client.stdlib.dsl.CopyOf
import remex.client.stdlib.dsl.CopyOfRange
import remex.client.stdlib.dsl.Count
import remex.client.stdlib.dsl.Distinct
import remex.client.stdlib.dsl.DistinctBy
import remex.client.stdlib.dsl.Drop
import remex.client.stdlib.dsl.DropLast
import remex.client.stdlib.dsl.DropWhile
import remex.client.stdlib.dsl.Filter
import remex.client.stdlib.dsl.FilterIndexed
import remex.client.stdlib.dsl.FilterIndexedTo
import remex.client.stdlib.dsl.FilterNot
import remex.client.stdlib.dsl.FilterNotTo
import remex.client.stdlib.dsl.FilterTo
import remex.client.stdlib.dsl.Find
import remex.client.stdlib.dsl.First
import remex.client.stdlib.dsl.FirstOrNull
import remex.client.stdlib.dsl.FlatMap
import remex.client.stdlib.dsl.FlatMapTo
import remex.client.stdlib.dsl.Fold
import remex.client.stdlib.dsl.ForEach
import remex.client.stdlib.dsl.ForEachIndexed
import remex.client.stdlib.dsl.GetOrNull
import remex.client.stdlib.dsl.GroupBy
import remex.client.stdlib.dsl.IndexOf
import remex.client.stdlib.dsl.IndexOfFirst
import remex.client.stdlib.dsl.IndexOfLast
import remex.client.stdlib.dsl.Intersect
import remex.client.stdlib.dsl.IsEmpty
import remex.client.stdlib.dsl.IsNotEmpty
import remex.client.stdlib.dsl.JoinToString
import remex.client.stdlib.dsl.Last
import remex.client.stdlib.dsl.LastIndexOf
import remex.client.stdlib.dsl.LastOrNull
import remex.client.stdlib.dsl.Map
import remex.client.stdlib.dsl.MapIndexed
import remex.client.stdlib.dsl.MapIndexedTo
import remex.client.stdlib.dsl.MapNotNull
import remex.client.stdlib.dsl.MapNotNullTo
import remex.client.stdlib.dsl.MapTo
import remex.client.stdlib.dsl.Max
import remex.client.stdlib.dsl.MaxBy
import remex.client.stdlib.dsl.MaxByOrNull
import remex.client.stdlib.dsl.MaxOf
import remex.client.stdlib.dsl.MaxOrNull
import remex.client.stdlib.dsl.MaxWith
import remex.client.stdlib.dsl.MaxWithOrNull
import remex.client.stdlib.dsl.Min
import remex.client.stdlib.dsl.MinBy
import remex.client.stdlib.dsl.MinByOrNull
import remex.client.stdlib.dsl.MinOf
import remex.client.stdlib.dsl.MinOrNull
import remex.client.stdlib.dsl.MinWith
import remex.client.stdlib.dsl.MinWithOrNull
import remex.client.stdlib.dsl.None
import remex.client.stdlib.dsl.Partition
import remex.client.stdlib.dsl.Random
import remex.client.stdlib.dsl.Reduce
import remex.client.stdlib.dsl.ReduceOrNull
import remex.client.stdlib.dsl.ReverseOrder
import remex.client.stdlib.dsl.Reversed
import remex.client.stdlib.dsl.Shuffled
import remex.client.stdlib.dsl.Sorted
import remex.client.stdlib.dsl.SortedBy
import remex.client.stdlib.dsl.SortedByDescending
import remex.client.stdlib.dsl.SortedDescending
import remex.client.stdlib.dsl.SortedWith
import remex.client.stdlib.dsl.Subtract
import remex.client.stdlib.dsl.Sum
import remex.client.stdlib.dsl.SumOf
import remex.client.stdlib.dsl.Take
import remex.client.stdlib.dsl.TakeLast
import remex.client.stdlib.dsl.TakeWhile
import remex.client.stdlib.dsl.ToCollection
import remex.client.stdlib.dsl.ToList
import remex.client.stdlib.dsl.ToSet
import remex.client.stdlib.dsl.Union
import remex.client.stdlib.dsl.Windowed
import remex.client.stdlib.dsl.Zip
import remex.tests.roundTrip
import kotlin.test.Test
import kotlin.test.assertEquals

// The array functions programs call, against Kotlin's on the same array.
class ArrayFunctionsTest {

    private val array = arrayOf(3, 1, 4, 1, 5)

    @Test
    fun queries() = roundTrip { client ->
        val computed by client.programs.creating(Int.adapter, Results) { _ ->
            val a = ArrayOf(Literal(3), Literal(1), Literal(4), Literal(1), Literal(5))

            Results(
                ListOf(
                    a.All { it GreaterThan Literal(0) }.ToString(),
                    a.Any { it GreaterThan Literal(4) }.ToString(),
                    a.None { it GreaterThan Literal(5) }.ToString(),
                    a.Count { it GreaterThan Literal(2) }.ToString(),
                    a.Contains(Literal(4)).ToString(),
                    (a ContentEquals ArrayOf(Literal(3), Literal(1))).ToString(),
                    a.ContentToString(),
                    a.Find { it GreaterThan Literal(3) }.ToString(),
                    a.First().ToString(), a.FirstOrNull().ToString(),
                    a.Last().ToString(), a.LastOrNull().ToString(),
                    a.GetOrNull(Literal(9)).ToString(), a.IndexOf(Literal(1)).ToString(),
                    a.LastIndexOf(Literal(1)).ToString(),
                    a.IndexOfFirst { it GreaterThan Literal(3) }.ToString(),
                    a.IndexOfLast { it GreaterThan Literal(3) }.ToString(),
                    a.IsEmpty().ToString(), a.IsNotEmpty().ToString(),
                    a.Max().ToString(), a.MaxOrNull().ToString(),
                    a.MaxBy { Literal(0) - it }.ToString(),
                    a.MaxByOrNull { Literal(0) - it }.ToString(),
                    a.MaxOf { it * Literal(2) }.ToString(),
                    a.MaxWith(ReverseOrder()).ToString(),
                    a.MaxWithOrNull(ReverseOrder()).ToString(),
                    a.Min().ToString(), a.MinOrNull().ToString(),
                    a.MinBy { Literal(0) - it }.ToString(),
                    a.MinByOrNull { Literal(0) - it }.ToString(),
                    a.MinOf { it * Literal(2) }.ToString(),
                    a.MinWith(ReverseOrder()).ToString(),
                    a.MinWithOrNull(ReverseOrder()).ToString()
                )
            )
        }

        val a = array

        val expected = listOf(
            a.all { it > 0 },
            a.any { it > 4 },
            a.none { it > 5 },
            a.count { it > 2 },
            a.contains(4),
            a contentEquals arrayOf(3, 1),
            a.contentToString(),
            a.find { it > 3 },
            a.first(), a.firstOrNull(),
            a.last(), a.lastOrNull(),
            a.getOrNull(9), a.indexOf(1),
            a.lastIndexOf(1),
            a.indexOfFirst { it > 3 },
            a.indexOfLast { it > 3 },
            a.isEmpty(), a.isNotEmpty(),
            a.max(), a.maxOrNull(),
            a.maxBy { -it },
            a.maxByOrNull { -it },
            a.maxOf { it * 2 },
            a.maxWith(reverseOrder()),
            a.maxWithOrNull(reverseOrder()),
            a.min(), a.minOrNull(),
            a.minBy { -it },
            a.minByOrNull { -it },
            a.minOf { it * 2 },
            a.minWith(reverseOrder()),
            a.minWithOrNull(reverseOrder())
        )

        assertEquals(expected.map { it.toString() }, computed(0).values)
    }

    @Test
    fun transforms() = roundTrip { client ->
        val computed by client.programs.creating(Int.adapter, Results) { _ ->
            val a = ArrayOf(Literal(3), Literal(1), Literal(4), Literal(1), Literal(5))
            val others = ListOf(Literal(1), Literal(9))

            Results(
                ListOf(
                    a.AsList().ToString(), a.ToList().ToString(), a.ToSet().ToString(),
                    a.Associate { Pair(it + Literal(1), it * Literal(2)) }.ToString(),
                    a.AssociateBy { it * Literal(10) }.ToString(),
                    a.AssociateWith { it * Literal(10) }.ToString(),
                    a.Chunked(Literal(2)).ToString(), a.Windowed(Literal(2)).ToString(),
                    a.Distinct().ToString(), a.DistinctBy { it % Literal(2) }.ToString(),
                    a.Drop(Literal(2)).ToString(), a.DropLast(Literal(2)).ToString(),
                    a.DropWhile { it GreaterThan Literal(2) }.ToString(),
                    a.Take(Literal(2)).ToString(), a.TakeLast(Literal(2)).ToString(),
                    a.TakeWhile { it GreaterThan Literal(2) }.ToString(),
                    a.Filter { it GreaterThan Literal(2) }.ToString(),
                    a.FilterNot { it GreaterThan Literal(2) }.ToString(),
                    a.FilterIndexed { index, _ ->
                        index GreaterThan Literal(1)
                    }.ToString(),
                    a.FlatMap { ListOf(it, it) }.ToString(),
                    a.GroupBy { it % Literal(2) }.ToString(),
                    a.Map { it * Literal(2) }.ToString(),
                    a.MapIndexed { index, value ->
                        index + value
                    }.ToString(),
                    a.MapNotNull { others.GetOrNull(it) }.ToString(),
                    a.Partition { it GreaterThan Literal(2) }.ToString(),
                    a.Reversed().ToString(), a.Sorted().ToString(),
                    a.SortedDescending().ToString(),
                    a.SortedBy { Literal(0) - it }.ToString(),
                    a.SortedByDescending { it }.ToString(),
                    a.SortedWith(ReverseOrder()).ToString(),
                    (a Intersect others).ToString(), (a Union others).ToString(),
                    (a Subtract others).ToString(), (a Zip others).ToString()
                )
            )
        }

        val a = array
        val others = listOf(1, 9)

        val expected = listOf(
            a.asList(), a.toList(), a.toSet(),
            a.associate { it + 1 to it * 2 },
            a.associateBy { it * 10 },
            a.associateWith { it * 10 },
            a.toList().chunked(2), a.toList().windowed(2),
            a.distinct(), a.distinctBy { it % 2 },
            a.drop(2), a.dropLast(2),
            a.dropWhile { it > 2 },
            a.take(2), a.takeLast(2),
            a.takeWhile { it > 2 },
            a.filter { it > 2 },
            a.filterNot { it > 2 },
            a.filterIndexed { index, _ ->
                index > 1
            },
            a.flatMap { listOf(it, it) },
            a.groupBy { it % 2 },
            a.map { it * 2 },
            a.mapIndexed { index, value ->
                index + value
            },
            a.mapNotNull { others.getOrNull(it) },
            a.partition { it > 2 },
            a.reversed(), a.sorted(),
            a.sortedDescending(),
            a.sortedBy { -it },
            a.sortedByDescending { it },
            a.sortedWith(reverseOrder()),
            a intersect others, a union others,
            a subtract others, a zip others
        )

        assertEquals(expected.map { it.toString() }, computed(0).values)
    }

    @Test
    fun folds() = roundTrip { client ->
        val computed by client.programs.creating(Int.adapter, Results) { _ ->
            val a = ArrayOf(Literal(3), Literal(1), Literal(4), Literal(1), Literal(5))
            var each by Literal(0)
            var indexed by Literal(0)

            a.ForEach { each += it }

            a.ForEachIndexed { index, value ->
                indexed += index * value
            }

            Results(
                ListOf(
                    a.Fold(Literal(1)) { total, value ->
                        total * value
                    }.ToString(),
                    a.Reduce { total, value ->
                        total + value
                    }.ToString(),
                    a.ReduceOrNull { total, value ->
                        total + value
                    }.ToString(),
                    a.Sum().ToString(), a.SumOf { it * Literal(2) }.ToString(),
                    a.Average().ToString(), a.JoinToString("-"),
                    a.AsFlow().Count().ToString(), each.ToString(), indexed.ToString()
                )
            )
        }

        val a = array
        var indexed = 0

        a.forEachIndexed { index, value ->
            indexed += index * value
        }

        val expected = listOf(
            a.fold(1) { total, value ->
                total * value
            },
            a.reduce { total, value ->
                total + value
            },
            a.reduceOrNull { total, value ->
                total + value
            },
            a.sum(), a.sumOf { it * 2 },
            a.average(), a.joinToString("-"),
            a.size, a.sum(), indexed
        )

        assertEquals(expected.map { it.toString() }, computed(0).values)
    }

    // The variants filling a given collection, which they return.
    @Test
    fun destinations() = roundTrip { client ->
        val computed by client.programs.creating(Int.adapter, Results) { _ ->
            val a = ArrayOf(Literal(3), Literal(1), Literal(4), Literal(1), Literal(5))
            val others = ListOf(Literal(1), Literal(9))

            Results(
                ListOf(
                    a.FilterTo(MutableListOf(Int.adapter)) { it GreaterThan Literal(2) }.ToString(),
                    a.FilterNotTo(MutableListOf(Int.adapter)) { it GreaterThan Literal(2) }
                        .ToString(),
                    a.FilterIndexedTo(MutableListOf(Int.adapter)) { index, _ ->
                        index GreaterThan Literal(1)
                    }.ToString(),
                    a.MapTo(MutableListOf(Int.adapter)) { it * Literal(2) }.ToString(),
                    a.MapIndexedTo(MutableListOf(Int.adapter)) { index, value ->
                        index + value
                    }.ToString(),
                    a.MapNotNullTo(MutableListOf(Int.adapter)) { others.GetOrNull(it) }
                        .ToString(),
                    a.FlatMapTo(MutableListOf(Int.adapter)) { ListOf(it, it) }.ToString(),
                    a.ToCollection(MutableListOf(Int.adapter)).ToString(),
                    a.AssociateTo(MutableMapOf(Int.adapter, Int.adapter)) {
                        Pair(it + Literal(1), it * Literal(2))
                    }.ToString(),
                    a.AssociateByTo(MutableMapOf(Int.adapter, Int.adapter)) { it * Literal(10) }
                        .ToString(),
                    a.AssociateWithTo(MutableMapOf(Int.adapter, Int.adapter)) {
                        it * Literal(10)
                    }.ToString()
                )
            )
        }

        val a = array
        val others = listOf(1, 9)

        val expected = listOf(
            a.filterTo(mutableListOf()) { it > 2 },
            a.filterNotTo(mutableListOf()) { it > 2 },
            a.filterIndexedTo(mutableListOf()) { index, _ ->
                index > 1
            },
            a.mapTo(mutableListOf()) { it * 2 },
            a.mapIndexedTo(mutableListOf()) { index, value ->
                index + value
            },
            a.mapNotNullTo(mutableListOf()) { others.getOrNull(it) },
            a.flatMapTo(mutableListOf()) { listOf(it, it) },
            a.toCollection(mutableListOf()),
            a.associateTo(mutableMapOf()) { it + 1 to it * 2 },
            a.associateByTo(mutableMapOf()) { it * 10 },
            a.associateWithTo(mutableMapOf()) { it * 10 }
        )

        assertEquals(expected.map { it.toString() }, computed(0).values)
    }

    // An empty array gives the null of the functions that may find nothing.
    @Test
    fun empty() = roundTrip { client ->
        val computed by client.programs.creating(Int.adapter, Results) { _ ->
            val a = ArrayOf(Int.adapter)

            Results(
                ListOf(
                    a.IsEmpty().ToString(), a.FirstOrNull().ToString(),
                    a.LastOrNull().ToString(), a.MaxOrNull().ToString(),
                    a.MinOrNull().ToString(), a.MaxByOrNull { it }.ToString(),
                    a.MinByOrNull { it }.ToString(),
                    a.MaxWithOrNull(ReverseOrder()).ToString(),
                    a.MinWithOrNull(ReverseOrder()).ToString(),
                    a.ReduceOrNull { total, value ->
                        total + value
                    }.ToString(),
                    a.Average().ToString(), a.Sum().ToString()
                )
            )
        }

        val a = emptyArray<Int>()

        val expected = listOf(
            a.isEmpty(), a.firstOrNull(),
            a.lastOrNull(), a.maxOrNull(),
            a.minOrNull(), a.maxByOrNull { it },
            a.minByOrNull { it },
            a.maxWithOrNull(reverseOrder()),
            a.minWithOrNull(reverseOrder()),
            a.reduceOrNull { total, value ->
                total + value
            },
            a.average(), a.sum()
        )

        assertEquals(expected.map { it.toString() }, computed(0).values)
    }

    // The sum of each kind of number, which widens bytes and shorts to an Int like Kotlin's.
    @Test
    fun sums() = roundTrip { client ->
        val computed by client.programs.creating(Int.adapter, Results) { _ ->
            Results(
                ListOf(
                    ArrayOf(Literal(100.toByte()), Literal(100.toByte())).Sum().ToString(),
                    ArrayOf(Literal(30_000.toShort()), Literal(30_000.toShort())).Sum().ToString(),
                    ArrayOf(Literal(Long.MAX_VALUE), Literal(1L)).Sum().ToString(),
                    ArrayOf(Literal(0.5f), Literal(0.25f)).Sum().ToString(),
                    ArrayOf(Literal(0.1), Literal(0.2)).Sum().ToString()
                )
            )
        }

        val expected = listOf(
            arrayOf<Byte>(100, 100).sum(),
            arrayOf<Short>(30_000, 30_000).sum(),
            arrayOf(Long.MAX_VALUE, 1L).sum(),
            arrayOf(0.5f, 0.25f).sum(),
            arrayOf(0.1, 0.2).sum()
        )

        assertEquals(expected.map { it.toString() }, computed(0).values)
    }

    // A random element and a shuffle keep to the elements of the array.
    @Test
    fun random() = roundTrip { client ->
        val computed by client.programs.creating(Int.adapter, Results) { _ ->
            val a = ArrayOf(Literal(3), Literal(1), Literal(4), Literal(1), Literal(5))

            Results(
                ListOf(
                    a.Contains(a.Random()).ToString(),
                    (a.Shuffled().Sorted() Equals a.Sorted()).ToString()
                )
            )
        }

        assertEquals(listOf("true", "true"), computed(0).values)
    }

    @Test
    fun bytes() = roundTrip { client ->
        val computed by client.programs.creating(Int.adapter, Results) { _ ->
            val bytes = Literal(byteArrayOf(1, 2, 3, 4))

            Results(
                ListOf(
                    bytes.CopyOf().ContentToString(), bytes.CopyOf(Literal(6)).ContentToString(),
                    bytes.CopyOfRange(Literal(1), Literal(3)).ContentToString(),
                    bytes.ContentEquals(Literal(byteArrayOf(1, 2, 3, 4))).ToString(),
                    bytes.ContentEquals(Literal(byteArrayOf(1, 2))).ToString()
                )
            )
        }

        val bytes = byteArrayOf(1, 2, 3, 4)

        val expected = listOf(
            bytes.copyOf().contentToString(), bytes.copyOf(6).contentToString(),
            bytes.copyOfRange(1, 3).contentToString(),
            bytes.contentEquals(byteArrayOf(1, 2, 3, 4)).toString(),
            bytes.contentEquals(byteArrayOf(1, 2)).toString()
        )

        assertEquals(expected, computed(0).values)
    }
}
