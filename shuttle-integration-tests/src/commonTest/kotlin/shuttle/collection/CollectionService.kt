package shuttle.collection

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.fold
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.FunctionTransfer
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service

// A flow lets the server handle each element as it arrives.
@FunctionInput
class Numbers(val values: Flow<Int>)

@FunctionTransfer
class Spot(val x: Int, val y: Int)

// A function receives its collections collected, so it needs no suspend.
@FunctionInput
class Tally(
    val values: List<Int>,
    val names: Set<String>,
    val codes: Array<Int>,
    val spots: List<Spot>
)

// Below an absent model, the streams and collections are never read.
@FunctionInput
class MaybeNumbers(val numbers: Numbers?)

@FunctionInput
class MaybeTally(val tally: Tally?)

// A nullable stream or collection travels behind its presence, like a nullable model.
@FunctionInput
class NullableNumbers(val values: Flow<Int>?)

@FunctionInput
class Counts(val tags: List<String>?, val codes: Array<Int>?, val extra: Set<Int> = setOf(100))

@FunctionInput
class Echo(val count: Int, val sink: FlowCollector<Int>?)

// A function returns its lists whole, which programs read in any order.
@FunctionOutput
class Rows(
    val values: List<Int>,
    val spots: List<Spot>,
    val tags: List<String>?,
    val names: Set<String>,
    val codes: Array<Int>
)

// Collections nest, in models and in the elements of flows.
@FunctionInput
class Grid(val rows: List<List<Int>>)

@FunctionTransfer
class Tagged(val name: String, val tags: Set<String>)

@FunctionOutput
class Matrix(val rows: List<List<Int>>, val tagged: List<Tagged>)

@FunctionInput
class Bag(val items: List<Int>)

@FunctionInput
class Bags(val bags: Flow<Bag>)

// A map travels whole, as its entries, its values may be collections or models.
@FunctionInput
class Scores(val scores: Map<String, Int>)

@FunctionOutput
class Ranking(val ranks: Map<String, List<Int>>, val points: Map<Int, Tagged>)

@Service(
    id = "test.CollectionService",
    functions = [
        Function("sum", Numbers::class, Int::class, suspend = true),
        Function("measure", Tally::class, Int::class),
        Function("sumIfAny", MaybeNumbers::class, Int::class, suspend = true),
        Function("measureIfAny", MaybeTally::class, Int::class),
        Function("sumOrNull", NullableNumbers::class, Int::class, suspend = true),
        Function("countAll", Counts::class, Int::class),
        Function("echoed", Echo::class, Boolean::class, suspend = true),
        Function("table", Int::class, Rows::class),
        Function("gridSum", Grid::class, Int::class),
        Function("square", Int::class, Matrix::class),
        Function("countItems", Bags::class, Int::class, suspend = true),
        Function("scoreSum", Scores::class, Int::class),
        Function("rank", Int::class, Ranking::class)
    ]
)
interface CollectionService

// Plain collections, as an existing app model has them. Programs read them as flows.
@ProgramInput
class Point(val x: Int, val y: Int)

@ProgramInput
class Batch(
    val values: List<Int>,
    val names: Set<String>,
    val words: Array<String>,
    val points: List<Point>
)

@ProgramOutput
class Total(val sum: Int, val count: Int, val area: Int)

@ProgramInput
class Shelf(val batch: Batch?)

@ProgramOutput
class Changed(
    val values: List<Int>,
    val before: List<Int>,
    val replaced: Int,
    val removed: Int,
    val retained: Boolean,
    val names: Set<String>,
    val added: Boolean,
    val again: Boolean,
    val cleared: Boolean,
    val empty: String,
    val array: String,
    val points: Int,
    val found: Boolean
)

@ProgramOutput
class Functions(
    val doubled: List<Int>,
    val large: List<Int>,
    val any: Boolean,
    val all: Boolean,
    val none: Boolean,
    val count: Int,
    val found: Int?,
    val missing: Int?,
    val folded: Int,
    val joined: String,
    val labels: String,
    val sum: Int,
    val max: Int,
    val min: Int,
    val sorted: List<Int>,
    val descending: List<Int>,
    val byY: List<Int>,
    val mixed: List<Int>,
    val visited: Int
)

@ProgramInput
class Lookup(val prices: Map<String, Int>)

@ProgramOutput
class Mapped(
    val prices: Map<String, Int>,
    val price: Int?,
    val missing: Int?,
    val has: Boolean,
    val keys: Set<String>,
    val values: List<Int>,
    val text: String,
    val equal: Boolean,
    val built: Map<String, Int>,
    val total: Int,
    val ranks: Map<String, List<Int>>,
    val tagged: Boolean,
    val sum: Int
)

@ProgramOutput
class Changes(
    val counts: Map<String, Int>,
    val original: Map<String, Int>,
    val replaced: Int?,
    val added: Int?,
    val removed: Int?,
    val missing: Int?,
    val names: Map<Int, String>,
    val text: String,
    val cleared: Boolean
)

@ProgramInput
class Layers(val rows: List<List<Int>>, val tags: Array<Set<String>>?)

@ProgramOutput
class Nested(
    val rows: List<List<Int>>,
    val text: String,
    val sum: Int,
    val cell: Int,
    val tag: Boolean
)

@ProgramOutput
class Shaped(
    val names: Set<String>,
    val codes: Array<Int>,
    val union: String,
    val contains: Boolean,
    val equal: Boolean,
    val content: String,
    val copy: List<Int>,
    val removed: Set<String>
)

@ProgramInput
class Feed(val values: List<Int>?, val events: Flow<Int>?, val sink: FlowCollector<Int>?)

@ProgramOutput
class Sums(val values: Int, val events: Int, val produced: Int, val absent: Int)

@ProgramOutput
class Listed(
    val values: List<Int>,
    val size: Int,
    val third: Int,
    val first: Int,
    val last: Int,
    val missing: Boolean,
    val index: Int,
    val contains: Boolean,
    val text: String,
    val equal: Boolean,
    val spots: String,
    val total: Int,
    val tags: List<String>?,
    val none: List<Int>?
)

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

@ServerService(CollectionService::class)
class CollectionServerService {

    override suspend fun sum(values: Flow<Int>): Int = values.fold(0) { sum, value ->
        sum + value
    }

    override fun measure(
        values: List<Int>,
        names: Set<String>,
        codes: Array<Int>,
        spots: List<Spot>
    ): Int = values.sum() + names.size + codes.sum() + spots.sumOf { it.x * it.y }

    override suspend fun sumIfAny(numbers: Numbers?): Int = numbers?.let { sum(it.values) } ?: -1

    override fun measureIfAny(tally: Tally?): Int =
        tally?.run { measure(values, names, codes, spots) } ?: -1

    override suspend fun sumOrNull(values: Flow<Int>?): Int = values?.let { sum(it) } ?: -1

    override fun countAll(tags: List<String>?, codes: Array<Int>?, extra: Set<Int>): Int =
        (tags?.size ?: 0) + (codes?.sum() ?: 0) + extra.sum()

    override fun table(value: Int): Rows =
        Rows(
            values = List(value) { it * 10 },
            spots = List(value) { Spot(it, it + 1) },
            tags = tags(value),
            names = setOf("a", "b", "a"),
            codes = Array(value) { it + 1 }
        )

    private fun tags(value: Int): List<String>? = if (value > 2) listOf("many") else null

    override fun gridSum(rows: List<List<Int>>): Int = rows.sumOf { it.sum() }

    override fun square(value: Int): Matrix = Matrix(
        rows = List(value) { row -> List(value) { row * value + it } },
        tagged = listOf(Tagged("a", setOf("x", "y")))
    )

    override fun scoreSum(scores: Map<String, Int>): Int = scores.values.sum()

    override fun rank(value: Int): Ranking = Ranking(
        ranks = mapOf("low" to listOf(0, 1), "high" to List(value) { it + 10 }),
        points = mapOf(1 to Tagged("one", setOf("x")))
    )

    override suspend fun countItems(bags: Flow<Bag>): Int =
        bags.fold(0) { count, bag -> count + bag.items.size }

    // True when a collector is given, which receives 0 until the count.
    override suspend fun echoed(count: Int, sink: FlowCollector<Int>?): Boolean {
        val collector = sink ?: return false
        repeat(count) { collector.emit(it) }
        return true
    }
}

@ServerEnvironment(CollectionServerService::class)
interface CollectionServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(CollectionService::class)
abstract class CollectionClientService

@ClientEnvironment(CollectionClientService::class)
interface CollectionClientEnvironment
