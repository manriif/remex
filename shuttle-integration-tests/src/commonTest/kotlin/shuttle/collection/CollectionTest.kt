package shuttle.collection

import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import shuttle.client.adapter.adapter
import shuttle.client.ShuttleClient
import shuttle.client.invocable.await
import shuttle.collection.dsl.Square
import shuttle.collection.dsl.GridSum
import shuttle.collection.dsl.Rank
import shuttle.collection.dsl.ScoreSum
import shuttle.collection.dsl.Measure
import shuttle.collection.dsl.Sum
import shuttle.collection.dsl.SumIfAny
import shuttle.collection.dsl.SumOrNull
import shuttle.collection.dsl.Table
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CollectionTest {

    // Lists, sets and arrays are iterated, and a list passes to a function taking a flow as one.
    @Test
    fun program() = collection { client ->
        val total by client.programs.creating(Batch, Total) { batch ->
            var count by 0
            var area by 0

            For(batch.names) { _, _ ->
                count += Literal(1)
            }

            For(batch.words) { _, _ ->
                count += Literal(1)
            }

            For(batch.points) { _, point ->
                area += point.x * point.y
            }

            Return(Total(Sum(batch.values.AsFlow()), count, area))
        }

        val batch = Batch(
            values = listOf(4, 5, 6),
            names = setOf("a", "b"),
            words = arrayOf("x"),
            points = listOf(Point(2, 3), Point(4, 2))
        )

        val result = total(batch).await()

        assertEquals(15, result.sum)
        assertEquals(3, result.count)
        assertEquals(14, result.area)
    }

    // An empty collection is an empty flow.
    @Test
    fun empty() = collection { client ->
        val total by client.programs.creating(Batch, Total) { batch ->
            Return(Total(Sum(batch.values.AsFlow()), Literal(0), Literal(0)))
        }

        val batch = Batch(emptyList(), emptySet(), emptyArray(), emptyList())

        assertEquals(0, total(batch).await().sum)
    }

    // A function receives lists, sets and arrays collected, nested models included.
    @Test
    fun functionCollections() = collection { client ->
        val tally = Tally(listOf(1, 2), setOf("a", "b", "a"), arrayOf(3), listOf(Spot(2, 3)))

        assertEquals(14, client.measure(tally).await())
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
            val measure = Measure(batch.values, batch.names, codes, spots.ToList())
            Return(Total(measure, Literal(0), Literal(0)))
        }

        val batch = Batch(listOf(4, 5, 6), setOf("a", "b"), emptyArray(), emptyList())

        assertEquals(42, measured(batch).await().sum)
    }

    // A nullable model may hold streams and collections. When it is absent, they are never read.
    @Test
    fun nullableFunctionModels() = collection { client ->
        assertEquals(6, client.sumIfAny(MaybeNumbers(Numbers(flowOf(1, 2, 3)))).await())
        assertEquals(-1, client.sumIfAny(MaybeNumbers(null)).await())

        val tally = Tally(listOf(1), emptySet(), emptyArray(), emptyList())

        assertEquals(1, client.measureIfAny(MaybeTally(tally)).await())
        assertEquals(-1, client.measureIfAny(MaybeTally(null)).await())
    }

    // A program reads the streams of a nullable model once it knows the model is present, and
    // passes a model holding a stream, or Null, to a function.
    @Test
    fun nullableProgramModels() = collection { client ->
        val shelved by client.programs.creating(Shelf, Total) { shelf ->
            var sum by -1

            If(shelf.batch.IsNotNull()) {
                sum = Sum(shelf.batch.OrThrow().values.AsFlow())
            }

            val given = SumIfAny(Numbers(Produce(Int.adapter) { it.Emit(Literal(7)) }))
            val absent = SumIfAny(Null)

            Return(Total(sum, given, absent))
        }

        val present = shelved(Shelf(Batch(listOf(4, 5), emptySet(), emptyArray(), emptyList())))
            .await()

        assertEquals(9, present.sum)
        assertEquals(7, present.count)
        assertEquals(-1, present.area)
        assertEquals(-1, shelved(Shelf(null)).await().sum)
    }

    // A nullable flow, collection or collector is null when not given, a defaulted one takes its
    // default.
    @Test
    fun nullableStreams() = collection { client ->
        assertEquals(3, client.sumOrNull(NullableNumbers(flowOf(1, 2))).await())
        assertEquals(-1, client.sumOrNull(NullableNumbers(null)).await())

        assertEquals(105, client.countAll(Counts(listOf("a", "b"), arrayOf(3))).await())
        assertEquals(100, client.countAll(Counts(null, null)).await())
        assertEquals(1, client.countAll(Counts(null, null, setOf(1))).await())

        val received = mutableListOf<Int>()

        assertEquals(true, client.echoed(Echo(2, FlowCollector { received += it })).await())
        assertEquals(false, client.echoed(Echo(2, null)).await())
        assertEquals(listOf(0, 1), received)
    }

    // A program reads a nullable collection or collector once it knows it is given, and passes
    // a nullable flow, a bare one or Null to a function.
    @Test
    fun nullableProgramStreams() = collection { client ->
        val summed by client.programs.creating(Feed, Sums) { feed ->
            var values by -1

            If(feed.values.IsNotNull()) {
                values = Literal(0)

                For(feed.values.OrThrow()) { _, value ->
                    values += value
                }
            }

            If(feed.sink.IsNotNull()) {
                feed.sink.OrThrow().Emit(Literal(1))
            }

            val events = SumOrNull(feed.events)
            val produced = SumOrNull(Produce(Int.adapter) { it.Emit(Literal(5)) })

            Return(Sums(values, events, produced, SumOrNull(Null)))
        }

        val received = mutableListOf<Int>()
        val given = Feed(listOf(1, 2), flowOf(4), FlowCollector { received += it })
        val present = summed(given).await()

        assertEquals(3, present.values)
        assertEquals(4, present.events)
        assertEquals(5, present.produced)
        assertEquals(-1, present.absent)
        assertEquals(listOf(1), received)

        val absent = summed(Feed(null, null, null)).await()

        assertEquals(-1, absent.values)
        assertEquals(-1, absent.events)
    }

    // A returned list comes back whole to the caller.
    @Test
    fun returnedList() = collection { client ->
        val rows = client.table(3).await()

        assertEquals(listOf(0, 10, 20), rows.values)
        assertEquals(listOf(1, 2, 3), rows.spots.map { it.y })
        assertEquals(listOf("many"), rows.tags)
        assertEquals(setOf("a", "b"), rows.names)
        assertEquals(listOf(1, 2, 3), rows.codes.toList())
        assertNull(client.table(1).await().tags)
    }

    // Sets keep distinct elements and compare in any order. An array changes in place, and a list
    // taken from it is a copy.
    @Test
    fun setsAndArrays() = collection { client ->
        val shaped by client.programs.creating(Batch, Shaped) { batch ->
            val rows = Table(Literal(3))
            val codes by rows.codes
            val copy by codes.ToList()

            codes[0] = Literal(9)

            Return(
                Shaped(
                    names = rows.names + batch.names,
                    codes = codes,
                    union = (rows.names + Literal("c") + Literal("a")).ToString(),
                    contains = rows.names Contains Literal("b"),
                    equal = rows.names Equals SetOf(Literal("b"), Literal("a")),
                    content = codes.ContentToString(),
                    copy = copy,
                    removed = rows.names - Literal("a")
                )
            )
        }

        val result = shaped(Batch(emptyList(), setOf("b", "z"), emptyArray(), emptyList())).await()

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
            val values = rows.values
            var total by 0

            For(values) { _, value ->
                total += value
            }

            Return(
                Listed(
                    values = values.SubList(Literal(1), Literal(3)) + Literal(99) + batch.values,
                    size = values.Size,
                    third = values[2],
                    first = values.First(),
                    last = values.Last(),
                    missing = values.GetOrNull(Literal(10)).IsNull(),
                    index = values.IndexOf(Literal(20)),
                    contains = values Contains Literal(30),
                    text = values.Reversed().ToString(),
                    equal = values Equals ListOf(Literal(0), Literal(10), Literal(20), Literal(30)),
                    spots = rows.spots.ToString(),
                    total = total + rows.spots[1].y,
                    tags = rows.tags,
                    none = Null
                )
            )
        }

        val result = listed(Batch(listOf(7, 8), emptySet(), emptyArray(), emptyList())).await()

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
        assertEquals(6, client.gridSum(Grid(listOf(listOf(1, 2), listOf(3)))).await())
        assertEquals(listOf(listOf(0, 1), listOf(2, 3)), client.square(2).await().rows)
        assertEquals(setOf("x", "y"), client.square(1).await().tagged.single().tags)

        val bags = flowOf(Bag(listOf(1, 2)), Bag(emptyList()), Bag(listOf(3)))
        assertEquals(3, client.countItems(Bags(bags)).await())

        val nested by client.programs.creating(Batch, Nested) { batch ->
            val matrix = Square(Literal(3))
            val rows = matrix.rows + ListOf(batch.values)

            Return(
                Nested(
                    rows = rows,
                    text = rows.ToString(),
                    sum = GridSum(rows),
                    cell = rows[1][2],
                    tag = matrix.tagged[0].tags Contains Literal("y")
                )
            )
        }

        val result = nested(Batch(listOf(9), emptySet(), emptyArray(), emptyList())).await()

        val rows = listOf(listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8), listOf(9))
        assertEquals(rows, result.rows)
        assertEquals("[[0, 1, 2], [3, 4, 5], [6, 7, 8], [9]]", result.text)
        assertEquals(45, result.sum)
        assertEquals(5, result.cell)
        assertEquals(true, result.tag)

        val layered by client.programs.creating(Layers, Nested) { layers ->
            Return(
                Nested(
                    rows = layers.rows,
                    text = layers.rows.ToString(),
                    sum = GridSum(layers.rows),
                    cell = layers.rows[1][0],
                    tag = layers.tags.IsNull()
                )
            )
        }

        val layers = listOf(listOf(1), listOf(2, 3))
        val absent = layered(Layers(layers, null)).await()

        assertEquals(layers, absent.rows)
        assertEquals("[[1], [2, 3]]", absent.text)
        assertEquals(6, absent.sum)
        assertEquals(2, absent.cell)
        assertEquals(true, absent.tag)
        assertEquals(false, layered(Layers(layers, arrayOf(setOf("a")))).await().tag)
    }

    // A program changes mutable lists and sets in place, with Kotlin's names and results. A
    // mutable collection is made once, so every use changes the same one.
    @Test
    fun mutableCollections() = collection { client ->
        val changed by client.programs.creating(Batch, Changed) { batch ->
            val values = batch.values.ToMutableList()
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

            names += batch.names
            names -= Literal("b")

            val cleared = MutableListOf(Literal(1), Literal(2))
            cleared.Clear()

            val array = ArrayOf(Literal(1), Literal(2))
            array[0] = Literal(3)

            val points = MutableListOf(Point)
            points += batch.points.Last()
            points.Add(batch.points.Last())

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
                    found = points Contains batch.points.Last()
                )
            )
        }

        val points = listOf(Point(1, 2), Point(3, 4))
        val result = changed(Batch(listOf(1, 2, 3), setOf("b", "a"), emptyArray(), points)).await()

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
            val values = batch.values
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
                    folded = values.Fold(Literal(10)) { total, value -> total + value },
                    joined = values.JoinToString(),
                    labels = batch.names.JoinToString("|", "<", ">") { it + "!" },
                    sum = values.Sum(),
                    max = values.Max(),
                    min = values.Min(),
                    sorted = values.Sorted(),
                    descending = values.SortedDescending(),
                    byY = batch.points.SortedByDescending { it.y }.Map { it.x },
                    mixed = mixed,
                    visited = visited
                )
            )
        }

        val points = listOf(Point(1, 2), Point(3, 4))
        val batch = Batch(listOf(3, 1, 2), setOf("b", "a"), emptyArray(), points)
        val result = functions(batch).await()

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

    // A map travels whole both ways. Programs read it by key, take its keys and values, build one
    // with MapOf and go over its entries.
    @Test
    fun maps() = collection { client ->
        assertEquals(3, client.scoreSum(Scores(mapOf("x" to 1, "y" to 2))).await())

        val ranking = client.rank(2).await()
        assertEquals(mapOf("low" to listOf(0, 1), "high" to listOf(10, 11)), ranking.ranks)
        assertEquals(setOf("x"), ranking.points.getValue(1).tags)

        val mapped by client.programs.creating(Lookup, Mapped) { lookup ->
            val prices = lookup.prices
            val built = MapOf(
                Literal("a") to Literal(1),
                Literal("b") to Literal(2),
                Literal("a") to Literal(3)
            )

            val reordered = MapOf(Literal("b") to Literal(2), Literal("a") to Literal(3))
            val ranked = Rank(Literal(2))
            var sum by 0

            For(prices) { _, entry -> sum += entry.value }

            Return(
                Mapped(
                    prices = prices,
                    price = prices[Literal("x")],
                    missing = prices[Literal("z")],
                    has = prices ContainsKey Literal("y"),
                    keys = prices.Keys,
                    values = prices.Values,
                    text = built.ToString(),
                    equal = built Equals reordered,
                    built = built,
                    total = ScoreSum(prices),
                    ranks = ranked.ranks,
                    tagged = ranked.points[Literal(1)].OrThrow().tags Contains Literal("x"),
                    sum = sum
                )
            )
        }

        val prices = mapOf("x" to 5, "y" to 7)
        val result = mapped(Lookup(prices)).await()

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

    // A program changes a mutable map in place, with Kotlin's names and results.
    @Test
    fun mutableMaps() = collection { client ->
        val changed by client.programs.creating(Lookup, Changes) { lookup ->
            val counts = lookup.prices.ToMutableMap()
            val replaced = counts.Put(Literal("x"), Literal(6))
            val added = counts.Put(Literal("z"), Literal(1))

            counts[Literal("w")] = Literal(2)

            val removed = counts.Remove(Literal("y"))
            val missing = counts.Remove(Literal("q"))

            counts += Literal("x") to Literal(9)
            counts += MapOf(Literal("v") to Literal(3))
            counts -= Literal("z")

            val names = MutableMapOf(Int.adapter, String.adapter)
            names[Literal(1)] = Literal("one")
            names += Literal(2) to Literal("two")

            val cleared = MutableMapOf(Literal("a") to Literal(1))
            cleared.Clear()

            Return(
                Changes(
                    counts = counts,
                    original = lookup.prices,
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

        val result = changed(Lookup(mapOf("x" to 5, "y" to 7))).await()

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

    private fun collection(block: suspend (ShuttleClient<CollectionClientEnvironment>) -> Unit) =
        runTest {
            val transport = MemoryTransport()
            val server = ShuttleServer(CollectionServerEnvironment(), transport)
            val client = ShuttleClient(CollectionClientEnvironment, transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
