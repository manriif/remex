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
package remex.tests.collection

import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.dsl.BlockScope
import remex.client.dsl.reference.MutableListReference
import remex.client.stdlib.dsl.All
import remex.client.stdlib.dsl.Any
import remex.client.stdlib.dsl.AsFlow
import remex.client.stdlib.dsl.AsList
import remex.client.stdlib.dsl.AssociateBy
import remex.client.stdlib.dsl.AssociateByTo
import remex.client.stdlib.dsl.AssociateTo
import remex.client.stdlib.dsl.AssociateWith
import remex.client.stdlib.dsl.AssociateWithTo
import remex.client.stdlib.dsl.Average
import remex.client.stdlib.dsl.Chunked
import remex.client.stdlib.dsl.Comparator
import remex.client.stdlib.dsl.CompareBy
import remex.client.stdlib.dsl.CompareByDescending
import remex.client.stdlib.dsl.CompareValues
import remex.client.stdlib.dsl.ContentToString
import remex.client.stdlib.dsl.Count
import remex.client.stdlib.dsl.Distinct
import remex.client.stdlib.dsl.DistinctBy
import remex.client.stdlib.dsl.Drop
import remex.client.stdlib.dsl.DropLast
import remex.client.stdlib.dsl.DropWhile
import remex.client.stdlib.dsl.Filter
import remex.client.stdlib.dsl.FilterIndexed
import remex.client.stdlib.dsl.FilterIndexedTo
import remex.client.stdlib.dsl.FilterKeys
import remex.client.stdlib.dsl.FilterNot
import remex.client.stdlib.dsl.FilterNotTo
import remex.client.stdlib.dsl.FilterTo
import remex.client.stdlib.dsl.Find
import remex.client.stdlib.dsl.FindLast
import remex.client.stdlib.dsl.First
import remex.client.stdlib.dsl.FirstOrNull
import remex.client.stdlib.dsl.FlatMap
import remex.client.stdlib.dsl.FlatMapTo
import remex.client.stdlib.dsl.Fold
import remex.client.stdlib.dsl.FoldIndexed
import remex.client.stdlib.dsl.ForEach
import remex.client.stdlib.dsl.ForEachIndexed
import remex.client.stdlib.dsl.GetOrElse
import remex.client.stdlib.dsl.GetOrNull
import remex.client.stdlib.dsl.GetOrPut
import remex.client.stdlib.dsl.GetValue
import remex.client.stdlib.dsl.GroupBy
import remex.client.stdlib.dsl.GroupByTo
import remex.client.stdlib.dsl.IndexOfFirst
import remex.client.stdlib.dsl.IndexOfLast
import remex.client.stdlib.dsl.Intersect
import remex.client.stdlib.dsl.JoinToString
import remex.client.stdlib.dsl.Last
import remex.client.stdlib.dsl.Lines
import remex.client.stdlib.dsl.Map
import remex.client.stdlib.dsl.MapIndexed
import remex.client.stdlib.dsl.MapIndexedTo
import remex.client.stdlib.dsl.MapKeys
import remex.client.stdlib.dsl.MapKeysTo
import remex.client.stdlib.dsl.MapNotNull
import remex.client.stdlib.dsl.MapNotNullTo
import remex.client.stdlib.dsl.MapTo
import remex.client.stdlib.dsl.MapValues
import remex.client.stdlib.dsl.MapValuesTo
import remex.client.stdlib.dsl.Max
import remex.client.stdlib.dsl.MaxBy
import remex.client.stdlib.dsl.MaxOf
import remex.client.stdlib.dsl.MaxOfOrNull
import remex.client.stdlib.dsl.MaxOrNull
import remex.client.stdlib.dsl.MaxWith
import remex.client.stdlib.dsl.MaxWithOrNull
import remex.client.stdlib.dsl.Min
import remex.client.stdlib.dsl.MinByOrNull
import remex.client.stdlib.dsl.MinOfOrNull
import remex.client.stdlib.dsl.MinOrNull
import remex.client.stdlib.dsl.MinWith
import remex.client.stdlib.dsl.NaturalOrder
import remex.client.stdlib.dsl.NoSuchElementException
import remex.client.stdlib.dsl.None
import remex.client.stdlib.dsl.OnEach
import remex.client.stdlib.dsl.Partition
import remex.client.stdlib.dsl.Random
import remex.client.stdlib.dsl.Reduce
import remex.client.stdlib.dsl.ReduceIndexed
import remex.client.stdlib.dsl.ReduceIndexedOrNull
import remex.client.stdlib.dsl.ReduceOrNull
import remex.client.stdlib.dsl.ReduceRight
import remex.client.stdlib.dsl.ReduceRightOrNull
import remex.client.stdlib.dsl.RemoveAll
import remex.client.stdlib.dsl.RetainAll
import remex.client.stdlib.dsl.ReverseOrder
import remex.client.stdlib.dsl.Reversed
import remex.client.stdlib.dsl.RunningFold
import remex.client.stdlib.dsl.Shuffled
import remex.client.stdlib.dsl.Sorted
import remex.client.stdlib.dsl.SortedByDescending
import remex.client.stdlib.dsl.SortedDescending
import remex.client.stdlib.dsl.SortedWith
import remex.client.stdlib.dsl.Split
import remex.client.stdlib.dsl.StartsWith
import remex.client.stdlib.dsl.Subtract
import remex.client.stdlib.dsl.Sum
import remex.client.stdlib.dsl.SumOf
import remex.client.stdlib.dsl.Take
import remex.client.stdlib.dsl.TakeLast
import remex.client.stdlib.dsl.TakeWhile
import remex.client.stdlib.dsl.Then
import remex.client.stdlib.dsl.ThenByDescending
import remex.client.stdlib.dsl.ToCollection
import remex.client.stdlib.dsl.ToIntOrNull
import remex.client.stdlib.dsl.ToList
import remex.client.stdlib.dsl.ToMap
import remex.client.stdlib.dsl.Union
import remex.client.stdlib.dsl.UnsupportedOperationException
import remex.client.stdlib.dsl.Windowed
import remex.client.stdlib.dsl.Zip
import remex.reference.ArrayReference
import remex.reference.IntReference
import remex.reference.ListReference
import remex.reference.OptionalReference
import remex.server.RemexServer
import remex.tests.TestTransport
import remex.tests.collection.dsl.BatchedSpots
import remex.tests.collection.dsl.Batches
import remex.tests.collection.dsl.CountSpots
import remex.tests.collection.dsl.Doubled
import remex.tests.collection.dsl.EchoOptionals
import remex.tests.collection.dsl.Fill
import remex.tests.collection.dsl.GridSum
import remex.tests.collection.dsl.Joined
import remex.tests.collection.dsl.Listing
import remex.tests.collection.dsl.Measure
import remex.tests.collection.dsl.PairUp
import remex.tests.collection.dsl.PairedBatch
import remex.tests.collection.dsl.PairedSpots
import remex.tests.collection.dsl.PresentSpots
import remex.tests.collection.dsl.Rank
import remex.tests.collection.dsl.ScoreSum
import remex.tests.collection.dsl.Square
import remex.tests.collection.dsl.Sum
import remex.tests.collection.dsl.SumBranches
import remex.tests.collection.dsl.SumIfAny
import remex.tests.collection.dsl.SumOrNull
import remex.tests.collection.dsl.Summed
import remex.tests.collection.dsl.Table
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CollectionTest {

    // A program writes a byte array like Kotlin, and a function fills the array it passes, which
    // the program reads back.
    @Test
    fun byteArrayWrites() = collection { client ->
        val written by client.programs.creating(Int.adapter, String.adapter) { size ->
            val bytes by ByteArray(size)

            bytes[0] = Literal(1.toByte())
            bytes[Literal(1)] = Literal(2.toByte())
            Fill(bytes, Literal(9.toByte()), Literal(2))

            Return(bytes.ContentToString())
        }

        assertEquals("[1, 2, 9, 9]", written(4))
    }

    // A vararg parameter takes several values, none, or an array spread with *, like Kotlin's, in
    // direct calls and in programs, where it takes an array the program holds too.
    @Test
    fun varargs() = collection { client ->
        assertEquals("a,b,c", client.joined(",", "a", "b", "c"))
        assertEquals("", client.joined(","))
        assertEquals("x-y", client.joined("-", *arrayOf("x", "y")))
        assertEquals(6, client.summed(1, 2, 3))
        assertEquals(0, client.summed())

        val joined by client.programs.creating(String.adapter, String.adapter) { separator ->
            val parts by Joined(separator, Literal("a"), Literal("b"))
            val none by Joined(separator)
            val sums = Summed(Literal(1), Literal(2)).ToString() + Summed().ToString()
            val spread by Joined(separator, ArrayOf(Literal("x"), Literal("y")))
            val spreadSum by Summed(ArrayOf(Literal(4), Literal(5)))

            Return(parts + "|" + none + "|" + sums + "|" + spread + spreadSum.ToString())
        }

        assertEquals("a;b||30|x;y9", joined(";"))
    }

    // A comparator with its own comparison, like Kotlin's Comparator { a, b -> }, sorts in the
    // program, alone or after keys. MaxWith and MinWith compare the same way.
    @Test
    fun customComparators() = collection { client ->
        val ordered by client.programs.creating(Batch, String.adapter) { batch ->
            val points = batch.Points

            val byYDescending = Comparator<Point.Reference> { a, b ->
                CompareValues(b.Y, a.Y)
            }

            val sorted = points.SortedWith(byYDescending)
            val mixed = points.SortedWith(CompareBy<Point.Reference> { it.X } Then byYDescending)
            val max by points.MaxWith(byYDescending)
            val min by points.MinWith(byYDescending)
            val bigger = batch.Values.Filter { it GreaterThan Literal(9) }

            val none = bigger.MaxWithOrNull(Comparator { a, b ->
                CompareValues(a, b)
            })

            val texts = listOf(sorted, mixed).map { list ->
                list.JoinToString(Literal(",")) { it.X.ToString() + it.Y.ToString() }
            }

            texts[0] + "/" + texts[1] + "/" + max.X.ToString() + max.Y.ToString() + "/" +
                    min.X.ToString() + min.Y.ToString() + "/" + none.ToString()
        }

        val points = listOf(Point(2, 1), Point(1, 5), Point(2, 3), Point(1, 2))
        val batch = Batch(listOf(3, 1, 2), emptySet(), arrayOf("b"), points)

        assertEquals("15,23,12,21/15,12,23,21/21/15/null", ordered(batch))
    }

    // A stdlib function takes Kotlin values for its builtins too, like JoinToString(", ").
    @Test
    fun kotlinValues() = collection { client ->
        val joined by client.programs.creating(Batch, String.adapter) { batch ->
            val taken = batch.Values.Take(2)
            val parts = Literal("a;b,c").Split(";", ",")

            taken.JoinToString(", ") + " " + parts.JoinToString("|", prefix = "[", postfix = "]")
        }

        val batch = Batch(listOf(3, 1, 2), emptySet(), arrayOf("b"), emptyList())

        assertEquals("3, 1 [a|b|c]", joined(batch))
    }

    // Split takes several delimiters, strings or chars, like Kotlin's: at each position, the first
    // one that matches splits the string.
    @Test
    fun splitDelimiters() = collection { client ->
        val split by client.programs.creating(String.adapter, String.adapter) { text ->
            val words by text.Split(Literal(", "), Literal(";"), Literal(","))
            val chars by text.Split(Literal(','), Literal(';'))
            val limited by text.Split(Literal(";"), Literal(","), limit = Literal(2))
            val cased by text.Split(Literal("B"), ignoreCase = Literal(true))

            Return(
                words.JoinToString(Literal("|")) + " / " + chars.JoinToString(Literal("|")) +
                        " / " + limited.JoinToString(Literal("|")) + " / " +
                        cased.JoinToString(Literal("|"))
            )
        }

        assertEquals("a|b|c|d / a| b|c|d / a| b;c,d / a, |;c,d", split("a, b;c,d"))
    }

    // Lists, sets and arrays are iterated, and a list passes to a function taking a flow as one.
    @Test
    fun program() = collection { client ->
        val total by client.programs.creating(Batch, Total) { batch ->
            var count by 0
            var area by 0

            For(batch.Names) { _, _ ->
                count += Literal(1)
            }

            For(batch.Words) { _, _ ->
                count += Literal(1)
            }

            For(batch.Points) { _, point ->
                area += point.X * point.Y
            }

            Return(Total(Sum(batch.Values.AsFlow()), count, area))
        }

        val batch = Batch(
            values = listOf(4, 5, 6),
            names = setOf("a", "b"),
            words = arrayOf("x"),
            points = listOf(Point(2, 3), Point(4, 2))
        )

        val result = total(batch)

        assertEquals(15, result.sum)
        assertEquals(3, result.count)
        assertEquals(14, result.area)
    }

    // An empty collection is an empty flow.
    @Test
    fun empty() = collection { client ->
        val total by client.programs.creating(Batch, Total) { batch ->
            Return(Total(Sum(batch.Values.AsFlow()), Literal(0), Literal(0)))
        }

        val batch = Batch(emptyList(), emptySet(), emptyArray(), emptyList())

        assertEquals(0, total(batch).sum)
    }

    // A function receives lists, sets and arrays collected, nested models included.
    @Test
    fun functionCollections() = collection { client ->
        val measured = client.measure(
            values = listOf(1, 2),
            names = setOf("a", "b"),
            codes = arrayOf(3),
            spots = listOf(Spot(2, 3))
        )

        assertEquals(14, measured)
    }

    // A program passes a list, flows for a set and an array, and collects a flow into a list.
    @Test
    fun programCollections() = collection { client ->
        val measured by client.programs.creating(Batch, Total) { batch ->
            val spots by Produce(Spot) { collector ->
                collector.Emit(Spot(Literal(2), Literal(3)))
                collector.Emit(Spot(Literal(1), Literal(4)))
            }

            val codes = ArrayOf(Literal(4), Literal(5), Literal(6))
            val measure = Measure(batch.Values, batch.Names, codes, spots.ToList())
            Return(Total(measure, Literal(0), Literal(0)))
        }

        val batch = Batch(listOf(4, 5, 6), setOf("a", "b"), emptyArray(), emptyList())

        assertEquals(42, measured(batch).sum)
    }

    // A nullable model may hold streams and collections. When it is absent, they are never read.
    @Test
    fun nullableFunctionModels() = collection { client ->
        assertEquals(6, client.sumIfAny(Numbers(flowOf(1, 2, 3))))
        assertEquals(-1, client.sumIfAny(null))

        val tally = Tally(listOf(1), emptySet(), emptyArray(), emptyList())

        assertEquals(1, client.measureIfAny(tally))
        assertEquals(-1, client.measureIfAny(null))
    }

    // A program reads the streams of a nullable model once it knows the model is present, and
    // passes a model holding a stream, or Null, to a function.
    @Test
    fun nullableProgramModels() = collection { client ->
        val shelved by client.programs.creating(Shelf, Total) { shelf ->
            var sum by -1

            If(shelf.Batch.IsNotNull()) {
                sum = Sum(shelf.Batch.OrThrow().Values.AsFlow())
            }

            val given = SumIfAny(Numbers(Produce(Int.adapter) { it.Emit(Literal(7)) }))
            val absent = SumIfAny(Null)

            Return(Total(sum, given, absent))
        }

        val present = shelved(Shelf(Batch(listOf(4, 5), emptySet(), emptyArray(), emptyList())))

        assertEquals(9, present.sum)
        assertEquals(7, present.count)
        assertEquals(-1, present.area)
        assertEquals(-1, shelved(Shelf(null)).sum)
    }

    // A nullable flow, collection or collector is null when not given, a defaulted one takes its
    // default.
    @Test
    fun nullableStreams() = collection { client ->
        assertEquals(3, client.sumOrNull(flowOf(1, 2)))
        assertEquals(-1, client.sumOrNull(null))

        assertEquals(105, client.countAll(listOf("a", "b"), arrayOf(3)))
        assertEquals(100, client.countAll(null, null))
        assertEquals(1, client.countAll(null, null, setOf(1)))

        val received = mutableListOf<Int>()

        assertEquals(true, client.echoed(2) { received += it })
        assertEquals(false, client.echoed(2, null))
        assertEquals(listOf(0, 1), received)
    }

    // A program reads a nullable collection or collector once it knows it is given, and passes
    // a nullable flow, a bare one or Null to a function.
    @Test
    fun nullableProgramStreams() = collection { client ->
        val summed by client.programs.creating(Feed, Sums) { feed ->
            var values by -1

            If(feed.Values.IsNotNull()) {
                values = Literal(0)

                For(feed.Values.OrThrow()) { _, value ->
                    values += value
                }
            }

            If(feed.Sink.IsNotNull()) {
                feed.Sink.OrThrow().Emit(Literal(1))
            }

            val events = SumOrNull(feed.Events)
            val produced = SumOrNull(Produce(Int.adapter) { it.Emit(Literal(5)) })

            Return(Sums(values, events, produced, SumOrNull(Null)))
        }

        val received = mutableListOf<Int>()
        val given = Feed(listOf(1, 2), flowOf(4)) { received += it }
        val present = summed(given)

        assertEquals(3, present.values)
        assertEquals(4, present.events)
        assertEquals(5, present.produced)
        assertEquals(-1, present.absent)
        assertEquals(listOf(1), received)

        val absent = summed(Feed(null, null, null))

        assertEquals(-1, absent.values)
        assertEquals(-1, absent.events)
    }

    // A returned list comes back whole to the caller.
    @Test
    fun returnedList() = collection { client ->
        val rows = client.table(3)

        assertEquals(listOf(0, 10, 20), rows.values)
        assertEquals(listOf(1, 2, 3), rows.spots.map { it.y })
        assertEquals(listOf("many"), rows.tags)
        assertEquals(setOf("a", "b"), rows.names)
        assertEquals(listOf(1, 2, 3), rows.codes.toList())
        assertNull(client.table(1).tags)
    }

    // Sets keep distinct elements and compare in any order. An array changes in place, and a list
    // taken from it is a copy.
    @Test
    fun setsAndArrays() = collection { client ->
        val shaped by client.programs.creating(Batch, Shaped) { batch ->
            val rows = Table(Literal(3))
            val codes by rows.Codes
            val copy by codes.ToList()

            codes[0] = Literal(9)

            Return(
                Shaped(
                    names = rows.Names + batch.Names,
                    codes = codes,
                    union = (rows.Names + Literal("c") + Literal("a")).ToString(),
                    contains = rows.Names Contains Literal("b"),
                    equal = rows.Names Equals SetOf(Literal("b"), Literal("a")),
                    content = codes.ContentToString(),
                    copy = copy,
                    removed = rows.Names - Literal("a")
                )
            )
        }

        val result = shaped(Batch(emptyList(), setOf("b", "z"), emptyArray(), emptyList()))

        assertEquals(setOf("a", "b", "z"), result.names)
        assertEquals(listOf(9, 2, 3), result.codes.toList())
        assertEquals("[a, b, c]", result.union)
        assertEquals(true, result.contains)
        assertEquals(true, result.equal)
        assertEquals("[9, 2, 3]", result.content)
        assertEquals(listOf(1, 2, 3), result.copy)
        assertEquals(setOf("b"), result.removed)
    }

    // A program reads a list a function returned in any order, searches it, builds new lists from
    // it and returns one, with Kotlin's names and results.
    @Test
    fun listOperations() = collection { client ->
        val listed by client.programs.creating(Batch, Listed) { batch ->
            val rows = Table(Literal(4))
            val values = rows.Values
            var total by 0

            For(values) { _, value ->
                total += value
            }

            Return(
                Listed(
                    values = values.SubList(Literal(1), Literal(3)) + Literal(99) + batch.Values,
                    size = values.Size,
                    third = values[2],
                    first = values.First(),
                    last = values.Last(),
                    missing = values.GetOrNull(Literal(10)).IsNull(),
                    index = values.IndexOf(Literal(20)),
                    contains = values Contains Literal(30),
                    text = values.Reversed().ToString(),
                    equal = values Equals ListOf(Literal(0), Literal(10), Literal(20), Literal(30)),
                    spots = rows.Spots.ToString(),
                    total = total + rows.Spots[1].Y,
                    tags = rows.Tags,
                    none = Null
                )
            )
        }

        val result = listed(Batch(listOf(7, 8), emptySet(), emptyArray(), emptyList()))

        assertEquals(listOf(10, 20, 99, 7, 8), result.values)
        assertEquals(4, result.size)
        assertEquals(20, result.third)
        assertEquals(0, result.first)
        assertEquals(30, result.last)
        assertEquals(true, result.missing)
        assertEquals(2, result.index)
        assertEquals(true, result.contains)
        assertEquals("[30, 20, 10, 0]", result.text)
        assertEquals(true, result.equal)
        val spots = "[Spot(x=0, y=1), Spot(x=1, y=2), Spot(x=2, y=3), Spot(x=3, y=4)]"
        assertEquals(spots, result.spots)
        assertEquals(62, result.total)
        assertEquals(listOf("many"), result.tags)
        assertNull(result.none)
    }

    // Collections nest in models and in the elements of flows, both ways.
    @Test
    fun nestedCollections() = collection { client ->
        assertEquals(6, client.gridSum(listOf(listOf(1, 2), listOf(3))))
        assertEquals(listOf(listOf(0, 1), listOf(2, 3)), client.square(2).rows)
        assertEquals(setOf("x", "y"), client.square(1).tagged.single().tags)

        val bags = flowOf(Bag(listOf(1, 2)), Bag(emptyList()), Bag(listOf(3)))
        assertEquals(3, client.countItems(bags))

        val nested by client.programs.creating(Batch, Nested) { batch ->
            val matrix = Square(Literal(3))
            val rows = matrix.Rows + ListOf(batch.Values)

            Return(
                Nested(
                    rows = rows,
                    text = rows.ToString(),
                    sum = GridSum(rows),
                    cell = rows[1][2],
                    tag = matrix.Tagged[0].Tags Contains Literal("y")
                )
            )
        }

        val result = nested(Batch(listOf(9), emptySet(), emptyArray(), emptyList()))

        val rows = listOf(listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8), listOf(9))
        assertEquals(rows, result.rows)
        assertEquals("[[0, 1, 2], [3, 4, 5], [6, 7, 8], [9]]", result.text)
        assertEquals(45, result.sum)
        assertEquals(5, result.cell)
        assertEquals(true, result.tag)

        val layered by client.programs.creating(Layers, Nested) { layers ->
            Return(
                Nested(
                    rows = layers.Rows,
                    text = layers.Rows.ToString(),
                    sum = GridSum(layers.Rows),
                    cell = layers.Rows[1][0],
                    tag = layers.Tags.IsNull()
                )
            )
        }

        val layers = listOf(listOf(1), listOf(2, 3))
        val absent = layered(Layers(layers, null))

        assertEquals(layers, absent.rows)
        assertEquals("[[1], [2, 3]]", absent.text)
        assertEquals(6, absent.sum)
        assertEquals(2, absent.cell)
        assertEquals(true, absent.tag)
        assertEquals(false, layered(Layers(layers, arrayOf(setOf("a")))).tag)
    }

    // A program changes mutable lists and sets in place, with Kotlin's names and results. A
    // mutable collection is made once, so every use changes the same one.
    @Test
    fun mutableCollections() = collection { client ->
        val changed by client.programs.creating(Batch, Changed) { batch ->
            val values = batch.Values.ToMutableList()
            val before by values.ToList()

            values += Literal(4)
            values.Add(Literal(0), Literal(0))

            val replaced = values.Set(Literal(1), Literal(10))
            val removed = values.RemoveAt(Literal(2))

            values -= Literal(4)
            values += ListOf(Literal(7), Literal(8))

            val retained = values.RetainAll(ListOf(Literal(0), Literal(3), Literal(7), Literal(8)))
            values[0] = Literal(5)

            val names = MutableSetOf(String.adapter)
            val added = names.Add(Literal("a"))
            val again = names.Add(Literal("a"))

            names += batch.Names
            names -= Literal("b")

            val cleared = MutableListOf(Literal(1), Literal(2))
            cleared.Clear()

            val array = ArrayOf(Literal(1), Literal(2))
            array[0] = Literal(3)

            val points = MutableListOf(Point)
            points += batch.Points.Last()
            points.Add(batch.Points.Last())

            Return(
                Changed(
                    values = values,
                    before = before,
                    replaced = replaced,
                    removed = removed,
                    retained = retained,
                    names = names,
                    added = added,
                    again = again,
                    cleared = cleared.IsEmpty(),
                    empty = EmptyList(Int.adapter).ToString(),
                    array = array.ContentToString(),
                    points = points.Size,
                    found = points Contains batch.Points.Last()
                )
            )
        }

        val points = listOf(Point(1, 2), Point(3, 4))
        val result = changed(Batch(listOf(1, 2, 3), setOf("b", "a"), emptyArray(), points))

        assertEquals(listOf(5, 3, 7, 8), result.values)
        assertEquals(listOf(1, 2, 3), result.before)
        assertEquals(1, result.replaced)
        assertEquals(2, result.removed)
        assertEquals(true, result.retained)
        assertEquals(setOf("a"), result.names)
        assertEquals(true, result.added)
        assertEquals(false, result.again)
        assertEquals(true, result.cleared)
        assertEquals("[]", result.empty)
        assertEquals("[3, 2]", result.array)
        assertEquals(2, result.points)
        assertEquals(true, result.found)
    }

    // Kotlin's collection functions, compiled to loops whose lambdas use the whole DSL.
    @Test
    fun collectionFunctions() = collection { client ->
        val functions by client.programs.creating(Batch, Functions) { batch ->
            val values = batch.Values
            var visited by 0

            values.ForEach { visited += it }

            val mixed = values.ToMutableList()
            mixed.AddAll(SetOf(Literal(5), Literal(3)))

            Return(
                Functions(
                    doubled = values.Map { it + it },
                    large = values.Filter { it GreaterThan Literal(1) },
                    any = values.Any { it Equals Literal(2) },
                    all = values.All { it GreaterThan Literal(0) },
                    none = values.None { it GreaterThan Literal(2) },
                    count = values.Count { it GreaterThan Literal(1) },
                    found = values.Find { it LessThan Literal(3) },
                    missing = values.Find { it GreaterThan Literal(9) },
                    folded = values.Fold(Literal(10)) { total, value ->
                        total + value
                    },
                    joined = values.JoinToString(),
                    labels = batch.Names.JoinToString(Literal("|"), Literal("<"), Literal(">")) {
                        it + "!"
                    },
                    sum = values.Sum(),
                    max = values.Max(),
                    min = values.Min(),
                    sorted = values.Sorted(),
                    descending = values.SortedDescending(),
                    byY = batch.Points.SortedByDescending { it.Y }.Map { it.X },
                    mixed = mixed,
                    visited = visited
                )
            )
        }

        val points = listOf(Point(1, 2), Point(3, 4))
        val batch = Batch(listOf(3, 1, 2), setOf("b", "a"), emptyArray(), points)
        val result = functions(batch)

        assertEquals(listOf(6, 2, 4), result.doubled)
        assertEquals(listOf(3, 2), result.large)
        assertEquals(true, result.any)
        assertEquals(true, result.all)
        assertEquals(false, result.none)
        assertEquals(2, result.count)
        assertEquals(1, result.found)
        assertNull(result.missing)
        assertEquals(16, result.folded)
        assertEquals("3, 1, 2", result.joined)
        assertEquals("<b!|a!>", result.labels)
        assertEquals(6, result.sum)
        assertEquals(3, result.max)
        assertEquals(1, result.min)
        assertEquals(listOf(1, 2, 3), result.sorted)
        assertEquals(listOf(3, 2, 1), result.descending)
        assertEquals(listOf(3, 1), result.byY)
        assertEquals(listOf(3, 1, 2, 5, 3), result.mixed)
        assertEquals(6, result.visited)
    }

    // A comparator sorts by its first key and breaks ties with the next ones, a null key first,
    // like Kotlin's.
    @Test
    fun comparators() = collection { client ->
        val sorted by client.programs.creating(Batch, String.adapter) { batch ->
            val points = batch.Points
            val byXThenY = points.SortedWith(CompareBy({ it.X }, { it.Y }))
            val byX = CompareBy<Point.Reference> { it.X }
            val reversed = points.SortedWith(byX.ThenByDescending { it.Y }.Reversed())
            val byYThenX = points.SortedWith(CompareByDescending<Point.Reference> { it.Y } Then byX)

            val values = batch.Values.ToMutableList()
            values.SortWith(ReverseOrder())

            val texts = listOf(byXThenY, reversed, byYThenX).map { sorted ->
                sorted.JoinToString(Literal(",")) { it.X.ToString() + it.Y.ToString() }
            }

            val numbers = ListOf(Literal("3"), Literal("x"), Literal("1"))
            val byNumber = numbers.SortedWith(CompareBy { it.ToIntOrNull() })

            texts.reduce { left, right ->
                left + "/" + right
            } + "/" +
                values.JoinToString(Literal(",")) + "/" +
                batch.Words.SortedWith(NaturalOrder()).JoinToString(Literal(",")) + "/" +
                byNumber.JoinToString(Literal(","))
        }

        val points = listOf(Point(2, 1), Point(1, 5), Point(2, 3), Point(1, 2))
        val batch = Batch(listOf(3, 1, 2), emptySet(), arrayOf("b", "c", "a"), points)

        assertEquals("12,15,21,23/21,23,12,15/15,23,12,21/3,2,1/a,b,c/x,1,3", sorted(batch))
    }

    // A map travels whole both ways. Programs read it by key, take its keys and values, build one
    // with MapOf and go over its entries.
    @Test
    fun maps() = collection { client ->
        assertEquals(3, client.scoreSum(mapOf("x" to 1, "y" to 2)))

        val ranking = client.rank(2)
        assertEquals(mapOf("low" to listOf(0, 1), "high" to listOf(10, 11)), ranking.ranks)
        assertEquals(setOf("x"), ranking.points.getValue(1).tags)

        val mapped by client.programs.creating(Lookup, Mapped) { lookup ->
            val prices = lookup.Prices
            val built = MapOf(
                Literal("a") To Literal(1),
                Literal("b") To Literal(2),
                Literal("a") To Literal(3)
            )

            val reordered = MapOf(Literal("b") To Literal(2), Literal("a") To Literal(3))
            val ranked = Rank(Literal(2))
            var sum by 0

            For(prices) { _, entry ->
                sum += entry.value
            }

            Return(
                Mapped(
                    prices = prices,
                    price = prices[Literal("x")],
                    missing = prices[Literal("z")],
                    has = prices ContainsKey Literal("y"),
                    keys = prices.Keys,
                    values = prices.Values.ToList(),
                    text = built.ToString(),
                    equal = built Equals reordered,
                    built = built,
                    total = ScoreSum(prices),
                    ranks = ranked.Ranks,
                    tagged = ranked.Points[Literal(1)].OrThrow().Tags Contains Literal("x"),
                    sum = sum
                )
            )
        }

        val prices = mapOf("x" to 5, "y" to 7)
        val result = mapped(Lookup(prices))

        assertEquals(prices, result.prices)
        assertEquals(5, result.price)
        assertNull(result.missing)
        assertEquals(true, result.has)
        assertEquals(setOf("x", "y"), result.keys)
        assertEquals(listOf(5, 7), result.values)
        assertEquals("{a=3, b=2}", result.text)
        assertEquals(true, result.equal)
        assertEquals(mapOf("a" to 3, "b" to 2), result.built)
        assertEquals(12, result.total)
        assertEquals(mapOf("low" to listOf(0, 1), "high" to listOf(10, 11)), result.ranks)
        assertEquals(true, result.tagged)
        assertEquals(12, result.sum)
    }

    // Pairs and triples travel like models, and programs build, read and compare them.
    @Test
    fun pairsAndTriples() = collection { client ->
        val direct = client.pairUp(
            pair = "a" to 1,
            triples = listOf(Triple(2, "b", Spot(3, 4))),
            maybe = null
        )

        assertEquals(1 to "a", direct.swapped)
        assertEquals(listOf("b" to 5), direct.pairs)
        assertNull(direct.absent)
        assertEquals(1, direct.nested.first.x)
        assertEquals(listOf(1), direct.nested.second)

        val tupled by client.programs.creating(Couples, Tuples) { couples ->
            val [name, count] = couples.Couple
            val built = Literal(1) To Literal("one")
            var sum by 0

            For(couples.Couples) { _, couple ->
                sum += couple.Second
            }

            val paired = PairUp(
                couples.Couple,
                ListOf(Triple(count, name, Spot(Literal(5), Literal(6)))),
                Pair(count, sum)
            )

            Return(
                Tuples(
                    couple = couples.Couple,
                    text = couples.Couple.ToString(),
                    first = name,
                    equal = couples.Couple Equals (Literal("x") To Literal(2)),
                    built = built,
                    triple = Triple(count, name, Literal(true)),
                    sum = sum,
                    listed = Pair(count, count + Literal(1)).ToList(),
                    maybe = couples.Maybe,
                    found = couples.Couples Contains couples.Couple,
                    paired = paired
                )
            )
        }

        val couples = Couples(
            couple = "x" to 2,
            couples = listOf("x" to 2, "y" to 3),
            maybe = Triple(1, 2, 3)
        )

        val result = tupled(couples)

        assertEquals("x" to 2, result.couple)
        assertEquals("(x, 2)", result.text)
        assertEquals("x", result.first)
        assertEquals(true, result.equal)
        assertEquals(1 to "one", result.built)
        assertEquals(Triple(2, "x", true), result.triple)
        assertEquals(5, result.sum)
        assertEquals(listOf(2, 3), result.listed)
        assertEquals(Triple(1, 2, 3), result.maybe)
        assertEquals(true, result.found)
        assertEquals(2 to "x", result.paired.swapped)
        assertEquals(listOf("x" to 7), result.paired.pairs)
        assertEquals(2 to 5, result.paired.absent)
    }

    // Maps have Kotlin's read functions, new maps and lambdas, compiled to loops.
    @Test
    fun mapFunctions() = collection { client ->
        val functions by client.programs.creating(Lookup, MapFunctions) { lookup ->
            val prices = lookup.Prices
            val cache = MutableMapOf(String.adapter, Int.adapter)
            val got = cache.GetOrPut(Literal("k")) { Literal(4) }
            val again = cache.GetOrPut(Literal("k")) { Literal(8) }

            Return(
                MapFunctions(
                    orDefault = prices.GetOrDefault(Literal("z"), Literal(1)),
                    orElse = prices.GetOrElse(Literal("x")) { Literal(0) },
                    containsValue = prices ContainsValue Literal(7),
                    entries = prices.Entries.Size,
                    pairs = prices.ToList(),
                    plus = prices + (Literal("z") To Literal(9)),
                    minus = prices - Literal("x"),
                    minusKeys = prices - SetOf(Literal("x"), Literal("y")),
                    filtered = prices.Filter { it.value GreaterThan Literal(5) },
                    filteredKeys = prices.FilterKeys { it Equals Literal("x") },
                    doubled = prices.MapValues { it.value * Literal(2) },
                    renamed = prices.MapKeys { it.key + "!" },
                    texts = prices.Map { it.key + it.value },
                    any = prices.Any { it.value GreaterThan Literal(6) },
                    all = prices.All { it.value GreaterThan Literal(6) },
                    count = prices.Count { it.value LessThan Literal(10) },
                    cache = cache,
                    got = got + again,
                    associated = ListOf(Literal("a") To Literal(1), Literal("b") To Literal(2))
                        .ToMap(),
                    first = prices.Keys.First(),
                    without = ListOf(Literal(1), Literal(2), Literal(1)) - Literal(1)
                )
            )
        }

        val result = functions(Lookup(mapOf("x" to 5, "y" to 7)))

        assertEquals(1, result.orDefault)
        assertEquals(5, result.orElse)
        assertEquals(true, result.containsValue)
        assertEquals(2, result.entries)
        assertEquals(listOf("x" to 5, "y" to 7), result.pairs)
        assertEquals(mapOf("x" to 5, "y" to 7, "z" to 9), result.plus)
        assertEquals(mapOf("y" to 7), result.minus)
        assertEquals(emptyMap(), result.minusKeys)
        assertEquals(mapOf("y" to 7), result.filtered)
        assertEquals(mapOf("x" to 5), result.filteredKeys)
        assertEquals(mapOf("x" to 10, "y" to 14), result.doubled)
        assertEquals(mapOf("x!" to 5, "y!" to 7), result.renamed)
        assertEquals(listOf("x5", "y7"), result.texts)
        assertEquals(true, result.any)
        assertEquals(false, result.all)
        assertEquals(2, result.count)
        assertEquals(mapOf("k" to 4), result.cache)
        assertEquals(8, result.got)
        assertEquals(mapOf("a" to 1, "b" to 2), result.associated)
        assertEquals("x", result.first)
        assertEquals(listOf(2, 1), result.without)
    }

    // Maps and elements may be nullable, and maps sit in collections and other maps.
    @Test
    fun optionalPlacements() = collection { client ->
        val echoed = client.echoOptionals(
            labels = mapOf("k" to 1),
            maps = listOf(mapOf("a" to 2), emptyMap()),
            spots = listOf(Spot(1, 2), null),
            rows = listOf(listOf(3), null),
            pairs = listOf(null, 4 to "d"),
            labeled = Labeled(mapOf("l" to 5))
        )

        assertEquals(mapOf("k" to 1), echoed.labels)
        assertEquals(listOf(mapOf("a" to 2), emptyMap()), echoed.maps)
        assertEquals(2, echoed.spots.first()?.y)
        assertNull(echoed.spots[1])
        assertEquals(listOf(listOf(3), null), echoed.rows)
        assertEquals(listOf(null, 4 to "d"), echoed.pairs)
        assertEquals(mapOf("l" to 5), echoed.labeled?.labels)
        assertEquals(mapOf("a" to mapOf(1 to "x")), echoed.nested)

        val empty = client.echoOptionals(
            labels = null,
            maps = emptyList(),
            spots = emptyList(),
            rows = emptyList(),
            pairs = emptyList(),
            labeled = null
        )

        assertNull(empty.labels)
        assertNull(empty.labeled)

        val gathered by client.programs.creating(Sparse, Gathered) { sparse ->
            var present by 0

            For(sparse.Points) { _, point ->
                If(point.IsNotNull()) {
                    present++
                }
            }

            Return(
                Gathered(
                    labels = sparse.Labels,
                    hasLabels = sparse.Labels.IsNotNull(),
                    present = present,
                    groups = sparse.Groups,
                    first = sparse.Groups[0][Literal("a")],
                    rows = sparse.Rows,
                    absentRow = sparse.Rows[1].IsNull()
                )
            )
        }

        val result = gathered(
            Sparse(
                labels = null,
                points = listOf(Point(1, 2), null, Point(3, 4)),
                groups = listOf(mapOf("a" to 5)),
                rows = listOf(listOf(1), null)
            )
        )

        assertNull(result.labels)
        assertEquals(false, result.hasLabels)
        assertEquals(2, result.present)
        assertEquals(listOf(mapOf("a" to 5)), result.groups)
        assertEquals(5, result.first)
        assertEquals(listOf(listOf(1), null), result.rows)
        assertEquals(true, result.absentRow)
    }

    // Collections of values that are not null fill places of nullable ones, like Kotlin's
    // List<Spot> given as a List<Spot?>: in a call, a branch, a variable and a result.
    @Test
    fun widenedPlacements() = collection { client ->
        val described by client.programs.creating(Int.adapter, String.adapter) { count ->
            val echoed by EchoOptionals(
                labels = Null,
                maps = ListOf(MapOf(Literal("a") To count)),
                spots = ListOf(Spot(count, Literal(3))),
                rows = ListOf(ListOf(count)),
                pairs = ListOf(count To Literal("p")),
                labeled = Null
            )

            val spot by echoed.Spots.First().Let { it.Y }.OrElse(Literal(-1))
            val row by echoed.Rows.First().Let { it.First() }.OrElse(Literal(-1))
            val pair by echoed.Pairs.First().Let { it.Second }.OrElse(Literal("-"))

            spot.ToString() + "," + row.ToString() + "," + pair
        }

        assertEquals("3,2,p", described(2))

        val merged by client.programs.creating(Boolean.adapter, Int.adapter) { bare ->
            val spots by If<ListReference<OptionalReference<Spot.Reference>>>(bare) {
                ListOf(Spot(Literal(1), Literal(2)))
            }.Else {
                ListOf(Null, Spot(Literal(3), Literal(4)))
            }

            var held by ListOf(Null, Spot(Literal(5), Literal(6)))
            held = ListOf(Spot(Literal(7), Literal(8)))

            val last by spots.Last().Let { it.X }.OrElse(Literal(-1))
            last * Literal(10) + held.First().Let { it.X }.OrElse(Literal(-1))
        }

        assertEquals(17, merged(true))
        assertEquals(37, merged(false))

        val gathered by client.programs.creating(Int.adapter, Gathered) { count ->
            Return(
                Gathered(
                    labels = Null,
                    hasLabels = Literal(false),
                    present = count,
                    groups = ListOf(MapOf(Literal("a") To count)),
                    first = Null,
                    rows = ListOf(ListOf(count)),
                    absentRow = Literal(false)
                )
            )
        }

        assertEquals(listOf(listOf(2)), gathered(2).rows)

        val streamed by client.programs.creating(SpotSink, Int.adapter) { input ->
            val present by PresentSpots { ListOf(Spot(it, it), Spot(it, it)) }
            val paired by PairedSpots { ListOf(Spot(it, it)) To it }
            val batched by BatchedSpots { SpotBatch(ListOf(Spot(it, it))) }
            val spots by Produce(Spot) { it.Emit(Spot(Literal(1), Literal(4))) }
            val counted by CountSpots(spots)

            input.Sink.Emit(ListOf(Spot(present, counted)))
            batched * Literal(1000) + paired * Literal(100) + present * Literal(10) + counted
        }

        val lists = mutableListOf<List<Spot?>>()

        assertEquals(4000 + 400 + 24, streamed(SpotSink { lists += it }))
        assertEquals(listOf(2 to 4), lists.single().map { it?.x to it?.y })

        val returned by client.programs.creating(Int.adapter, SpotFlow) { count ->
            val spots by Produce(Spot) { it.Emit(Spot(count, Literal(5))) }
            Return(SpotFlow(spots))
        }

        assertEquals(listOf(2 to 5), returned(2).spots.toList().map { it?.x to it?.y })
    }

    // A collection that Kotlin types with nullable elements is laid out so from its creation, even
    // when built from models: it takes Null later, and a model holding a list of itself is laid out
    // so at every depth. A lambda kept with a narrower result type gives its result laid out like
    // the result of the function, and so does an array spread into a vararg.
    @Test
    fun nullableElements() = collection { client ->
        val filled by client.programs.creating(Int.adapter, Int.adapter) { count ->
            val list: MutableListReference<OptionalReference<Spot.Reference>> =
                MutableListOf(Spot(count, count))

            val array: ArrayReference<OptionalReference<Spot.Reference>> =
                ArrayOf(Spot(count, count), Spot(count, count))

            val narrow = ListOf(Spot(count, count))
            val wide: ListReference<OptionalReference<Spot.Reference>> = narrow

            list.Add(Null)
            array[0] = Null

            val listed by PresentSpots { list }
            val arrayed by PresentSpots { array.ToMutableList() }
            val added by PresentSpots { wide.Plus(Null) }

            listed * Literal(100) + arrayed * Literal(10) + added
        }

        assertEquals(111, filled(2))

        val branched by client.programs.creating(Int.adapter, Int.adapter) { count ->
            val leaf = Branch(Literal(4), ListOf(Null(Branch)))
            val third = Branch(Literal(3), ListOf(leaf))
            val second = Branch(Literal(2), ListOf(third))

            SumBranches(Branch(count, ListOf(second)))
        }

        assertEquals(10, branched(1))

        val batched by client.programs.creating(Int.adapter, Int.adapter) { count ->
            val listed by Batches { ListOf(SpotBatch(ListOf(Spot(it, count)))) }
            val paired by PairedBatch { SpotBatch(ListOf(Spot(count, it))) To count }

            listed * Literal(100) + paired
        }

        assertEquals(500 + 6 + 1, batched(1))

        val kept by client.programs.creating(Int.adapter, Int.adapter) { count ->
            val make: BlockScope<Nothing>.(IntReference) -> ListReference<Spot.Reference>
                by Lambda { ListOf(Spot(it, count)) }

            PresentSpots(make)
        }

        assertEquals(1, kept(3))

        val spread by client.programs.creating(Int.adapter, Int.adapter) { count ->
            val others: Array<ListReference<Spot.Reference>> = arrayOf(ListOf(Spot(count, count)))

            val nested = ListOf<ListReference<OptionalReference<Spot.Reference>>>(
                ListOf(Spot(Literal(0), Literal(0))),
                *others
            )


            nested.Get(Literal(1)).Get(Literal(0)).Let { it.X }.OrElse(Literal(-1))
        }

        assertEquals(2, spread(2))
    }

    // Primitive arrays travel and change like arrays of their builtins.
    @Test
    fun primitiveArrays() = collection { client ->
        val primitived = client.primitiveArrays(
            ints = intArrayOf(1, 2, 3),
            flags = booleanArrayOf(true, false),
            grid = listOf(doubleArrayOf(0.5, 1.0), doubleArrayOf(2.0)),
            letters = charArrayOf('a', 'b')
        )

        assertContentEquals(intArrayOf(3, 2, 1), primitived.ints)
        assertContentEquals(longArrayOf(6), primitived.longs)
        assertContentEquals(booleanArrayOf(true, false), primitived.flags)
        assertEquals(3.5, primitived.total)
        assertContentEquals(charArrayOf('a', 'b'), primitived.letters)

        val cooked by client.programs.creating(Raw, Cooked) { raw ->
            val sorted = raw.Ints.CopyOf()

            sorted.Sort()

            Return(
                Cooked(
                    sorted = sorted,
                    doubled = raw.Ints.Map { it * Literal(2) },
                    chars = Literal("hey").ToCharArray(),
                    typed = ListOf(Literal(1), Literal(2)).ToTypedArray(),
                    shorts = raw.Shorts,
                    sum = raw.Ints.Sum()
                )
            )
        }

        val result = cooked(Raw(intArrayOf(3, 1, 2), null))

        assertContentEquals(intArrayOf(1, 2, 3), result.sorted)
        assertEquals(listOf(6, 2, 4), result.doubled)
        assertContentEquals("hey".toCharArray(), result.chars)
        assertContentEquals(intArrayOf(1, 2), result.typed)
        assertNull(result.shorts)
        assertEquals(6, result.sum)
    }

    // Arrays have the functions of collections, and change in place like Kotlin's.
    @Test
    fun arrayFunctions() = collection { client ->
        val graded by client.programs.creating(Grades, Graded) { grades ->
            val values = grades.Values
            val sorted = values.CopyOf()
            val reversed = values.CopyOf()
            val filled = values.CopyOf()
            val view = filled.AsList()
            val descending = MutableListOf(Literal(1), Literal(3), Literal(2))

            sorted.Sort()
            reversed.Reverse()
            filled.Fill(Literal(7))
            filled[0] = Literal(9)
            descending.SortDescending()

            Return(
                Graded(
                    last = values.Last(),
                    lastIndex = values.LastIndex,
                    missing = values.GetOrNull(Literal(5)),
                    doubled = values.Map { it * Literal(2) },
                    large = values.Filter { it GreaterThan Literal(1) },
                    sum = values.Sum(),
                    max = values.Max(),
                    joined = values.JoinToString(Literal("-")),
                    any = values.Any { it Equals Literal(2) },
                    count = values.Count { it LessThan Literal(3) },
                    sorted = sorted,
                    reversed = reversed,
                    filled = filled,
                    squares = Array(Literal(3)) { it * it },
                    plus = values + Literal(4),
                    view = view,
                    descending = descending,
                    empty = ArrayOf(Int.adapter).Size
                )
            )
        }

        val result = graded(Grades(arrayOf(3, 1, 2)))

        assertEquals(2, result.last)
        assertEquals(2, result.lastIndex)
        assertNull(result.missing)
        assertEquals(listOf(6, 2, 4), result.doubled)
        assertEquals(listOf(3, 2), result.large)
        assertEquals(6, result.sum)
        assertEquals(3, result.max)
        assertEquals("3-1-2", result.joined)
        assertEquals(true, result.any)
        assertEquals(2, result.count)
        assertContentEquals(arrayOf(1, 2, 3), result.sorted)
        assertContentEquals(arrayOf(2, 1, 3), result.reversed)
        assertContentEquals(arrayOf(9, 7, 7), result.filled)
        assertContentEquals(arrayOf(0, 1, 4), result.squares)
        assertContentEquals(arrayOf(3, 1, 2, 4), result.plus)
        assertEquals(listOf(9, 7, 7), result.view)
        assertEquals(listOf(3, 2, 1), result.descending)
        assertEquals(0, result.empty)
    }

    // Kotlin's other collection functions, string splits and builders.
    @Test
    fun moreFunctions() = collection { client ->
        val computed by client.programs.creating(Words, Computed) { input ->
            val words = input.Words
            val numbers = input.Numbers
            val known = MapOf(Literal("bob") To Literal(3))
            val lengths by words.AssociateWith { it.Length }
            var indexSum by 0
            var missing by "none"

            numbers.ForEachIndexed { index, _ ->
                indexSum += index
            }

            val changed = numbers.ToMutableList()

            changed.RemoveAll { it Equals Literal(1) }
            changed.RetainAll { it GreaterThan Literal(3) }
            changed.AddAll(Literal(0), ListOf(Literal(9)))
            changed.AddAll(ArrayOf(Literal(7)))

            val shuffled = MutableListOf(Literal(1), Literal(2), Literal(3))

            shuffled.Shuffle()
            shuffled.Sort()

            Try {
                val _ = known.GetValue(Literal("zed"))
            }.Catch(NoSuchElementException) { _ ->
                missing = Literal("caught")
            }

            Return(
                Computed(
                    max = numbers.MaxOrNull(),
                    min = numbers.MinOrNull(),
                    longest = words.MaxBy { it.Length },
                    shortest = words.MinByOrNull { it.Length },
                    maxLength = words.MaxOf { it.Length },
                    lengthSum = words.SumOf { it.Length },
                    average = numbers.Average(),
                    reduced = numbers.Reduce { total, value ->
                        total + value
                    },
                    byteSum = input.Bytes.Sum(),
                    firstA = words.First { it.StartsWith(Literal("a")) },
                    lastA = words.Last { it.StartsWith(Literal("a")) },
                    noZ = words.FirstOrNull { it.StartsWith(Literal("z")) },
                    firstBob = words.IndexOfFirst { it Equals Literal("bob") },
                    lastBob = words.IndexOfLast { it Equals Literal("bob") },
                    containsAll = numbers ContainsAll ListOf(Literal(1), Literal(5)),
                    count = numbers.Count(),
                    any = numbers.Any(),
                    distinct = numbers.Distinct(),
                    distinctBy = words.DistinctBy { it.Length },
                    flat = words.Take(Literal(2)).FlatMap { it.ToList() },
                    known = words.MapNotNull { known[it] },
                    indexed = numbers.MapIndexed { index, value ->
                        index * value
                    },
                    early = numbers.FilterIndexed { index, _ ->
                        index LessThan Literal(2)
                    },
                    indexSum = indexSum,
                    taken = numbers.TakeWhile { it LessThan Literal(4) },
                    dropped = numbers.DropWhile { it LessThan Literal(4) },
                    partition = numbers.Partition { it GreaterThan Literal(2) },
                    zipped = numbers.Take(Literal(2)) Zip words,
                    zipText = numbers.Take(Literal(2)).Zip(words) { number, word ->
                        word + number
                    },
                    grouped = words.GroupBy { it.Length },
                    lengths = lengths,
                    byLength = words.AssociateBy { it.Length },
                    chunks = numbers.Chunked(Literal(2)),
                    windows = numbers.Windowed(Literal(3)),
                    tail = numbers.Drop(Literal(3)),
                    lastTwo = numbers.TakeLast(Literal(2)),
                    head = numbers.DropLast(Literal(4)),
                    intersect = numbers Intersect ListOf(Literal(1), Literal(5), Literal(9)),
                    union = numbers Union ListOf(Literal(9)),
                    subtract = numbers Subtract ListOf(Literal(1)),
                    shuffledSize = numbers.Shuffled().Size,
                    randomFound = numbers Contains numbers.Random(),
                    changed = changed,
                    shuffled = shuffled,
                    parts = input.Text.Split(Literal(",")),
                    lines = input.Text.Lines(),
                    bytesList = input.Data.ToList(),
                    built = BuildList(Int.adapter) { list ->
                        list += Literal(1)
                        list += Literal(2)
                    },
                    builtSet = BuildSet(Int.adapter) { it += Literal(4) },
                    builtMap = BuildMap(String.adapter, Int.adapter) { map ->
                        map[Literal("k")] = Literal(1)
                    },
                    builtText = BuildString { text ->
                        text.Append("x")
                        text.Append(Literal(2))
                    },
                    value = known.GetValue(Literal("bob")),
                    longestEntry = lengths.MaxBy { it.value }.key,
                    missing = missing
                )
            )
        }

        val words = listOf("apple", "bob", "cat", "apricot", "bob")
        val input = Words(
            words = words,
            numbers = listOf(3, 1, 4, 1, 5),
            bytes = listOf(1, 2, 3),
            text = "a,b,,c\nd",
            data = byteArrayOf(7, 8)
        )

        val result = computed(input)

        assertEquals(5, result.max)
        assertEquals(1, result.min)
        assertEquals("apricot", result.longest)
        assertEquals("bob", result.shortest)
        assertEquals(7, result.maxLength)
        assertEquals(21, result.lengthSum)
        assertEquals(2.8, result.average)
        assertEquals(14, result.reduced)
        assertEquals(6, result.byteSum)
        assertEquals("apple", result.firstA)
        assertEquals("apricot", result.lastA)
        assertNull(result.noZ)
        assertEquals(1, result.firstBob)
        assertEquals(4, result.lastBob)
        assertEquals(true, result.containsAll)
        assertEquals(5, result.count)
        assertEquals(true, result.any)
        assertEquals(listOf(3, 1, 4, 5), result.distinct)
        assertEquals(listOf("apple", "bob", "apricot"), result.distinctBy)
        assertEquals("applebob".toList(), result.flat)
        assertEquals(listOf(3, 3), result.known)
        assertEquals(listOf(0, 1, 8, 3, 20), result.indexed)
        assertEquals(listOf(3, 1), result.early)
        assertEquals(10, result.indexSum)
        assertEquals(listOf(3, 1), result.taken)
        assertEquals(listOf(4, 1, 5), result.dropped)
        assertEquals(listOf(3, 4, 5) to listOf(1, 1), result.partition)
        assertEquals(listOf(3 to "apple", 1 to "bob"), result.zipped)
        assertEquals(listOf("apple3", "bob1"), result.zipText)

        val grouped = mapOf(
            5 to listOf("apple"),
            3 to listOf("bob", "cat", "bob"),
            7 to listOf("apricot")
        )

        assertEquals(grouped, result.grouped)

        assertEquals(mapOf("apple" to 5, "bob" to 3, "cat" to 3, "apricot" to 7), result.lengths)
        assertEquals(mapOf(5 to "apple", 3 to "bob", 7 to "apricot"), result.byLength)
        assertEquals(listOf(listOf(3, 1), listOf(4, 1), listOf(5)), result.chunks)
        assertEquals(listOf(listOf(3, 1, 4), listOf(1, 4, 1), listOf(4, 1, 5)), result.windows)
        assertEquals(listOf(1, 5), result.tail)
        assertEquals(listOf(1, 5), result.lastTwo)
        assertEquals(listOf(3), result.head)
        assertEquals(setOf(1, 5), result.intersect)
        assertEquals(setOf(3, 1, 4, 5, 9), result.union)
        assertEquals(setOf(3, 4, 5), result.subtract)
        assertEquals(5, result.shuffledSize)
        assertEquals(true, result.randomFound)
        assertEquals(listOf(9, 4, 5, 7), result.changed)
        assertEquals(listOf(1, 2, 3), result.shuffled)
        assertEquals(listOf("a", "b", "", "c\nd"), result.parts)
        assertEquals(listOf("a,b,,c", "d"), result.lines)
        assertEquals(listOf<Byte>(7, 8), result.bytesList)
        assertEquals(listOf(1, 2), result.built)
        assertEquals(setOf(4), result.builtSet)
        assertEquals(mapOf("k" to 1), result.builtMap)
        assertEquals("x2", result.builtText)
        assertEquals(3, result.value)
        assertEquals("apricot", result.longestEntry)
        assertEquals("caught", result.missing)
    }

    // Keys, values and entries are views, which change a mutable map. A null value takes the
    // default, like Kotlin's getOrElse.
    @Test
    fun mapViews() = collection { client ->
        val viewed by client.programs.creating(Readings, Viewed) { readings ->
            val counts = MutableMapOf(Literal("a") To Literal(1), Literal("b") To Literal(2))
            val keys by counts.Keys

            counts[Literal("c")] = Literal(3)

            val sizeAfterPut by keys.Size

            counts.Keys.Remove(Literal("a"))
            counts.Values.Remove(Literal(2))

            val cache = readings.Values.ToMutableMap()
            val got = cache.GetOrPut(Literal("n")) { Literal(5) }

            val scaled = MutableMapOf(Literal("a") To Literal(1), Literal("b") To Literal(2))
            var previous by 0
            var seen by 0

            For(scaled) { _, entry ->
                previous += entry.SetValue(entry.value * Literal(10))
                seen += entry.value
            }

            scaled.Entries.RemoveAll(scaled.Entries.Filter { it.value GreaterThan Literal(15) })

            Return(
                Viewed(
                    sizeAfterPut = sizeAfterPut,
                    remaining = counts,
                    values = counts.Values.ToList(),
                    orElse = readings.Values.GetOrElse(Literal("n")) { Literal(7) },
                    cache = cache,
                    got = got,
                    scaled = scaled,
                    previous = previous,
                    seen = seen
                )
            )
        }

        val result = viewed(Readings(mapOf("x" to 1, "n" to null)))

        assertEquals(3, result.sizeAfterPut)
        assertEquals(mapOf("c" to 3), result.remaining)
        assertEquals(listOf(3), result.values)
        assertEquals(7, result.orElse)
        assertEquals(mapOf("x" to 1, "n" to 5), result.cache)
        assertEquals(5, result.got)
        assertEquals(mapOf("a" to 10), result.scaled)
        assertEquals(3, result.previous)
        assertEquals(30, result.seen)
    }

    // A program changes a mutable map in place, with Kotlin's names and results.
    @Test
    fun mutableMaps() = collection { client ->
        val changed by client.programs.creating(Lookup, Changes) { lookup ->
            val counts = lookup.Prices.ToMutableMap()
            val replaced = counts.Put(Literal("x"), Literal(6))
            val added = counts.Put(Literal("z"), Literal(1))

            counts[Literal("w")] = Literal(2)

            val removed = counts.Remove(Literal("y"))
            val missing = counts.Remove(Literal("q"))

            counts += Literal("x") To Literal(9)
            counts += MapOf(Literal("v") To Literal(3))
            counts -= Literal("z")

            val names = MutableMapOf(Int.adapter, String.adapter)
            names[Literal(1)] = Literal("one")
            names += Literal(2) To Literal("two")

            val cleared = MutableMapOf(Literal("a") To Literal(1))
            cleared.Clear()

            Return(
                Changes(
                    counts = counts,
                    original = lookup.Prices,
                    replaced = replaced,
                    added = added,
                    removed = removed,
                    missing = missing,
                    names = names,
                    text = names.ToString(),
                    cleared = cleared.IsEmpty()
                )
            )
        }

        val result = changed(Lookup(mapOf("x" to 5, "y" to 7)))

        assertEquals(listOf("x" to 9, "w" to 2, "v" to 3), result.counts.toList())
        assertEquals(mapOf("x" to 5, "y" to 7), result.original)
        assertEquals(5, result.replaced)
        assertNull(result.added)
        assertEquals(7, result.removed)
        assertNull(result.missing)
        assertEquals(mapOf(1 to "one", 2 to "two"), result.names)
        assertEquals("{1=one, 2=two}", result.text)
        assertEquals(true, result.cleared)
    }

    // Like Kotlin, the To variants fill the destination as they go, Reduce on an empty
    // collection throws UnsupportedOperationException, and a sublist of a mutable list writes
    // through to it.
    @Test
    fun parity() = collection { client ->
        val parity by client.programs.creating(Batch, String.adapter) { batch ->
            val values = batch.Values
            val words = batch.Words
            val prices = MapOf(Literal("a") To Literal(1), Literal("b") To Literal(5))
            val names = MapOf(Literal(1) To Literal("one"), Literal(2) To Literal("two"))
            val unique = MutableListOf(Int.adapter)

            values.FilterTo(unique) { (unique Contains it).Not() }

            val lists = listOf(
                unique,
                values.FilterNotTo(MutableSetOf(Int.adapter)) { it GreaterThan Literal(2) },
                values.FilterIndexedTo(MutableListOf(Int.adapter)) { index, _ ->
                    index LessThan Literal(2)
                },
                values.MapTo(MutableSetOf(Int.adapter)) { it * Literal(2) },
                values.MapIndexedTo(MutableListOf(Int.adapter)) { index, value ->
                    index + value
                },
                values.FilterNot { it GreaterThan Literal(2) }
            ).map { it.JoinToString(Literal(",")) }

            val texts = listOf(
                values.MapNotNullTo(MutableListOf(String.adapter)) { names[it] },
                words.FlatMapTo(MutableListOf(String.adapter)) { ListOf(it, it) },
                words.ToCollection(MutableListOf(String.adapter)),
                prices.MapTo(MutableListOf(String.adapter)) { it.key }
            ).map { it.JoinToString(Literal(",")) }

            val maps = listOf(
                values.AssociateByTo(MutableMapOf(Int.adapter, Int.adapter)) { it * Literal(10) },
                values.AssociateTo(MutableMapOf(Int.adapter, Int.adapter)) { it To it * it },
                prices.MapValuesTo(MutableMapOf(String.adapter, Int.adapter)) {
                    it.value * Literal(10)
                }.MapKeysTo(MutableMapOf(Int.adapter, Int.adapter)) { it.value },
                words.AssociateWithTo(MutableMapOf(String.adapter, Int.adapter)) { it.Length }
                    .MapKeysTo(MutableMapOf(Int.adapter, Int.adapter)) { it.value },
                prices.FilterTo(MutableMapOf(String.adapter, Int.adapter)) {
                    it.value LessThan Literal(3)
                }.MapKeysTo(MutableMapOf(Int.adapter, Int.adapter)) { it.value },
                prices.FilterNotTo(MutableMapOf(String.adapter, Int.adapter)) {
                    it.value LessThan Literal(3)
                }.MapKeysTo(MutableMapOf(Int.adapter, Int.adapter)) { it.value }
            ).map { map ->
                map.Map { it.key.ToString() + "=" + it.value.ToString() }.JoinToString(Literal(","))
            }

            var reduced by "none"

            Try {
                val _ = MutableListOf(Int.adapter).Reduce { total, value ->
                    total + value
                }
            }.Catch(UnsupportedOperationException) { throwable ->
                reduced = throwable.Data.Message.OrElse(Literal("?"))
            }

            val changed = values.ToMutableList()
            val view by changed.SubList(Literal(1), Literal(3))

            view[0] = Literal(9)
            view.Add(Literal(7))

            (lists + texts + maps).reduce { left, right ->
                left + "/" + right
            } + "/" +
                reduced + "/" +
                values.ReduceOrNull { total, value ->
                    total + value
                }.ToString() + "/" +
                MutableListOf(Int.adapter).ReduceOrNull { total, value ->
                    total + value
                }
                    .ToString() + "/" +
                changed.JoinToString(Literal(","))
        }

        val batch = Batch(listOf(3, 1, 2, 3, 1), emptySet(), arrayOf("b", "cc", "a"), emptyList())

        assertEquals(
            "3,1,2/1,2/3,1/6,2,4/3,2,4,6,5/1,2,1/one,two,one/b,b,cc,cc,a,a/b,cc,a/a,b/" +
                "30=3,10=1,20=2/3=9,1=1,2=4/10=10,50=50/1=1,2=2/1=1/5=5/" +
                "Empty collection can't be reduced./10/null/3,9,2,7,3,1",
            parity(batch)
        )
    }

    // The stdlib functions of collections, generic over their elements like Kotlin's.
    @Test
    fun stdlibFunctions() = collection { client ->
        val folded by client.programs.creating(Batch, String.adapter) { batch ->
            val values = batch.Values
            var visited by 0
            var reduced by "none"

            val each by values.OnEach { visited += it }

            Try {
                val _ = MutableListOf(Int.adapter).ReduceIndexed { _, total, value ->
                    total + value
                }
            }.Catch(UnsupportedOperationException) { throwable ->
                reduced = throwable.Data.Message.OrElse(Literal("?"))
            }

            listOf(
                values.FindLast { it GreaterThan Literal(2) }.ToString(),
                values.MaxOfOrNull { it * Literal(2) }.ToString(),
                values.MinOfOrNull { it * Literal(2) }.ToString(),
                values.FoldIndexed(Literal(0)) { index, total, value ->
                    total + index * value
                }
                    .ToString(),
                values.ReduceIndexed { index, total, value ->
                    total + index + value
                }.ToString(),
                values.RunningFold(Literal(0)) { total, value ->
                    total + value
                }
                    .JoinToString(Literal(",")),
                each.Size.ToString() + ":" + visited,
                values.Windowed(Literal(2)) { it.Sum() }.JoinToString(Literal(",")),
                values.Windowed(Literal(2), Literal(2), Literal(true)) { it.Size }
                    .JoinToString(Literal(",")),
                reduced
            ).reduce { left, right ->
                left + "/" + right
            }
        }

        val batch = Batch(listOf(3, 1, 2, 3, 1), emptySet(), emptyArray(), emptyList())

        assertEquals(
            "3/6/2/18/20/0,3,4,6,9,10/5:10/4,3,5,4/2,2,1/Empty collection can't be reduced.",
            folded(batch)
        )
    }

    // A function declared with type aliases is called like one declared with their types.
    @Test
    fun aliases() = collection { client ->
        assertEquals(7, client.doubled(3, listOf("a")))

        val doubled by client.programs.creating(Int.adapter, Int.adapter) { amount ->
            Doubled(amount, ListOf(Literal("a"), Literal("b")))
        }

        assertEquals(8, doubled(3))
    }

    // Reductions from the right, groups into a destination and flat maps of map entries, like
    // Kotlin's, with Kotlin's messages for empty arrays and lists.
    @Test
    fun reductions() = collection { client ->
        val reduced by client.programs.creating(Batch, String.adapter) { batch ->
            val values = batch.Values
            val prices = MapOf(Literal("a") To Literal(1), Literal("b") To Literal(2))
            val groups = MutableMapOf(Literal(9) To MutableListOf(Literal(9)))
            var emptyArray by "none"
            var emptyList by "none"

            values.GroupByTo(groups) { it % Literal(2) }

            Try {
                val _ = ArrayOf(Literal(1)).Take(Literal(0)).ToTypedArray()
                    .Reduce { total, value ->
                        total + value
                    }
            }.Catch(UnsupportedOperationException) { throwable ->
                emptyArray = throwable.Message.OrElse(Literal("?"))
            }

            Try {
                val _ = MutableListOf(Int.adapter).ReduceRight { value, total ->
                    value + total
                }
            }.Catch(UnsupportedOperationException) { throwable ->
                emptyList = throwable.Message.OrElse(Literal("?"))
            }

            listOf(
                values.ReduceRight { value, total ->
                    total * Literal(10) + value
                }.ToString(),
                MutableListOf(Int.adapter).ReduceRightOrNull { value, total ->
                    value + total
                }
                    .ToString(),
                values.ReduceIndexedOrNull { index, total, value ->
                    total + index * value
                }
                    .ToString(),
                groups.Map { it.key.ToString() + "=" + it.value.JoinToString(Literal(",")) }
                    .JoinToString(Literal(";")),
                prices.FlatMap { ListOf(it.key, it.key) }.JoinToString(Literal(",")),
                prices.FlatMapTo(MutableSetOf(String.adapter)) { ListOf(it.key) }
                    .JoinToString(Literal(",")),
                emptyArray,
                emptyList
            ).reduce { left, right ->
                left + "/" + right
            }
        }

        val batch = Batch(listOf(3, 1, 2), emptySet(), emptyArray(), emptyList())

        assertEquals(
            "213/null/8/9=9;1=3,1;0=2/a,a,b,b/a,b/" +
                "Empty array can't be reduced./Empty list can't be reduced.",
            reduced(batch)
        )
    }

    // An input is the same value at each read, like a Kotlin parameter. So a change to an array
    // of the input stays.
    @Test
    fun inputReadTwice() = collection { client ->
        val changed by client.programs.creating(Batch, String.adapter) { batch ->
            batch.Words[0] = Literal("changed")
            Return(batch.Words.ContentToString())
        }

        val batch = Batch(listOf(1, 2, 3), emptySet(), arrayOf("a", "b"), emptyList())
        assertEquals("[changed, b]", changed(batch))
    }

    // A list of the input goes to a function as it came, before the program reads it and after.
    @Test
    fun inputListToFunction() = collection { client ->
        val summed by client.programs.creating(Grid, Total) { grid ->
            val untouched by GridSum(grid.Rows)
            val size by grid.Rows.Size
            val corner by grid.Rows[1][0]
            val read by GridSum(grid.Rows)

            Return(Total(sum = untouched + read, count = size, area = corner))
        }

        val total = summed(Grid(listOf(listOf(1, 2), listOf(3), emptyList())))

        assertEquals(12, total.sum)
        assertEquals(3, total.count)
        assertEquals(3, total.area)
        assertEquals(6, client.gridSum(listOf(listOf(1, 2), listOf(3))))
        assertEquals(0, client.gridSum(emptyList()))
    }

    // A set and a map of the input go to a function as they came, before the program reads them
    // and after. A direct call gives them to its function straight from the message.
    @Test
    fun inputSetAndMapToFunction() = collection { client ->
        val inventory by client.programs.creating(Catalog, Inventory) { catalog ->
            val untouched by Listing(catalog.Names, catalog.Prices)
            val sizes by catalog.Names.Size + catalog.Prices.Size
            val known by catalog.Prices ContainsKey Literal("y")
            val read by Listing(catalog.Names, catalog.Prices)

            Return(Inventory(untouched, sizes, known, read))
        }

        val catalog = Catalog(linkedSetOf("b", "a"), linkedMapOf("y" to 2, "x" to 1))
        val result = inventory(catalog)

        assertEquals("b,a|y=2,x=1", result.untouched)
        assertEquals(4, result.sizes)
        assertTrue(result.known)
        assertEquals("b,a|y=2,x=1", result.read)
        assertEquals("b,a|y=2,x=1", client.listing(catalog.names, catalog.prices))
        assertEquals("|", client.listing(emptySet(), emptyMap()))
    }

    // A function reads a flow of the client as its elements came, several at a time, whatever
    // they hold and however many they are.
    @Test
    fun longFlowOfModels() = collection { client ->
        val bags = List(1_000) { index -> Bag(List(index % 4) { it }) }
        val spots = List(1_000) { if (it % 3 == 0) null else Spot(it, 1) }

        assertEquals(bags.sumOf { it.items.size }, client.countItems(bags.asFlow()))
        assertEquals(spots.count { it != null }, client.countSpots(spots.asFlow()))
    }

    // Lists hold lists of lists, each level laid out like any other.
    @Test
    fun nestedLists() = collection { client ->
        val cube = client.cube(2)

        assertEquals(
            listOf(listOf(listOf(0, 1), listOf(1, 2)), listOf(listOf(1, 2), listOf(2, 3))),
            cube
        )

        assertEquals(12, client.cubeSum(cube))
    }

    private fun collection(block: suspend (RemexClient<CollectionClientEnvironment>) -> Unit) =
        runTest {
            val transport = TestTransport()
            val server = RemexServer.local(CollectionServerEnvironment(), transport)
            val client = RemexClient(CollectionClientEnvironment(), transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
