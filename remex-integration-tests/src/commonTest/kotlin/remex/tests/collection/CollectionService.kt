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
@file:Suppress("unused")

package remex.tests.collection

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.fold
import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.Defaulted
import remex.annotation.Model
import remex.annotation.ProgramOnly
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service

// A flow lets the server handle each element as it arrives.
@Model
class Numbers(val values: Flow<Int>)

@Model
class Spot(val x: Int, val y: Int)

// A function receives its collections collected, so it needs no suspend.
@Model
class Tally(
    val values: List<Int>,
    val names: Set<String>,
    val codes: Array<Int>,
    val spots: List<Spot>
)

// Below an absent model, the streams and collections are never read.
@Model
class MaybeNumbers(val numbers: Numbers?)

@Model
@Defaulted
class Counts(val tags: List<String>?, val codes: Array<Int>?, val extra: Set<Int> = setOf(100))

@Model
class Echo(val count: Int, val sink: FlowCollector<Int>?)

// A function returns its lists whole, which programs read in any order.
@Model
class Rows(
    val values: List<Int>,
    val spots: List<Spot>,
    val tags: List<String>?,
    val names: Set<String>,
    val codes: Array<Int>
)

// Collections nest, in models and in the elements of flows.
@Model
class Grid(val rows: List<List<Int>>)

@Model
class Tagged(val name: String, val tags: Set<String>)

@Model
class Matrix(val rows: List<List<Int>>, val tagged: List<Tagged>)

@Model
class Bag(val items: List<Int>)

@Model
class Ranking(val ranks: Map<String, List<Int>>, val points: Map<Int, Tagged>)

// A pair or a triple travels as its parts, like a model, in any position.
@Model
class Pairs(
    val pair: Pair<String, Int>,
    val triples: List<Triple<Int, String, Spot>>,
    val maybe: Pair<Int, Int>?
)

@Model
class Paired(
    val swapped: Pair<Int, String>,
    val pairs: List<Pair<String, Int>>,
    val absent: Pair<Int, Int>?,
    val nested: Pair<Spot, List<Int>>
)

// Maps may be nullable and sit in collections, elements may be nullable, at any depth.
@Model
class Labeled(val labels: Map<String, Int>)

@Model
class Optioned(
    val labels: Map<String, Int>?,
    val maps: List<Map<String, Int>>,
    val spots: List<Spot?>,
    val rows: List<List<Int>?>,
    val pairs: List<Pair<Int, String>?>,
    val labeled: Labeled?,
    val nested: Map<String, Map<Int, String>>
)

@Model
class Primitived(
    val ints: IntArray,
    val longs: LongArray,
    val flags: BooleanArray?,
    val total: Double,
    val letters: CharArray
)

// Aliases, which both sides read as the types they stand for.
typealias Amount = Int

typealias Labels<T> = List<T>

@Service(id = "test.CollectionService")
interface CollectionService {

    fun doubled(amount: Amount, labels: Labels<String>?): Amount

    suspend fun sum(values: Flow<Int>): Int

    fun measure(values: List<Int>, names: Set<String>, codes: Array<Int>, spots: List<Spot>): Int

    suspend fun sumIfAny(numbers: Numbers?): Int

    fun measureIfAny(tally: Tally?): Int

    suspend fun sumOrNull(values: Flow<Int>?): Int

    fun countAll(tags: List<String>?, codes: Array<Int>?, extra: Set<Int> = setOf(100)): Int

    suspend fun echoed(count: Int, sink: FlowCollector<Int>?): Boolean

    fun table(value: Int): Rows

    fun gridSum(rows: List<List<Int>>): Int

    fun cube(size: Int): List<List<List<Int>>>

    fun cubeSum(cube: List<List<List<Int>>>): Int

    fun square(value: Int): Matrix

    suspend fun countItems(bags: Flow<Bag>): Int

    fun scoreSum(scores: Map<String, Int>): Int

    fun rank(value: Int): Ranking

    fun pairUp(
        pair: Pair<String, Int>,
        triples: List<Triple<Int, String, Spot>>,
        maybe: Pair<Int, Int>?
    ): Paired

    fun echoOptionals(
        labels: Map<String, Int>?,
        maps: List<Map<String, Int>>,
        spots: List<Spot?>,
        rows: List<List<Int>?>,
        pairs: List<Pair<Int, String>?>,
        labeled: Labeled?
    ): Optioned

    fun primitiveArrays(
        ints: IntArray,
        flags: BooleanArray?,
        grid: List<DoubleArray>,
        letters: CharArray
    ): Primitived

    // Fills an array of the caller from an index, like Kotlin's fill. A direct call passes its
    // arrays by copy, so only programs call it.
    @ProgramOnly
    fun fill(bytes: ByteArray, value: Byte, from: Int)

    // Vararg parameters, like Kotlin's: several values, or an array spread with *.
    fun joined(separator: String, vararg parts: String): String

    fun summed(vararg values: Int): Int

    // Collections of nullable models, which a program fills with values that are not null: the
    // result of a lambda and the elements of a flow.
    fun presentSpots(make: (Int) -> List<Spot?>): Int

    fun pairedSpots(make: (Int) -> Pair<List<Spot?>, Int>): Int

    fun batchedSpots(make: (Int) -> SpotBatch): Int

    suspend fun countSpots(spots: Flow<Spot?>): Int

    // Input models in a collection and in a pair, which a lambda gives.
    fun batches(make: (Int) -> List<SpotBatch?>): Int

    fun pairedBatch(make: (Int) -> Pair<SpotBatch?, Int>): Int

    // A model holding a list of itself, at any depth.
    fun sumBranches(branch: Branch): Int

    // A set and a map, in the order that they came.
    fun listing(names: Set<String>, prices: Map<String, Int>): String
}

// Plain collections, as an existing app model has them. Programs read them as flows.
@Model
class Point(val x: Int, val y: Int)

@Model
class Batch(
    val values: List<Int>,
    val names: Set<String>,
    val words: Array<String>,
    val points: List<Point>
)

@Model
class Total(val sum: Int, val count: Int, val area: Int)

@Model
class Catalog(val names: Set<String>, val prices: Map<String, Int>)

@Model
class Inventory(val untouched: String, val sizes: Int, val known: Boolean, val read: String)

@Model
class Shelf(val batch: Batch?)

@Model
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

@Model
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

@Model
class Lookup(val prices: Map<String, Int>)

@Model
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

@Model
class MapFunctions(
    val orDefault: Int,
    val orElse: Int,
    val containsValue: Boolean,
    val entries: Int,
    val pairs: List<Pair<String, Int>>,
    val plus: Map<String, Int>,
    val minus: Map<String, Int>,
    val minusKeys: Map<String, Int>,
    val filtered: Map<String, Int>,
    val filteredKeys: Map<String, Int>,
    val doubled: Map<String, Int>,
    val renamed: Map<String, Int>,
    val texts: List<String>,
    val any: Boolean,
    val all: Boolean,
    val count: Int,
    val cache: Map<String, Int>,
    val got: Int,
    val associated: Map<String, Int>,
    val first: String,
    val without: List<Int>
)

@Model
class Sparse(
    val labels: Map<String, Int>?,
    val points: List<Point?>,
    val groups: List<Map<String, Int>>,
    val rows: List<List<Int>?>
)

@Model
class Gathered(
    val labels: Map<String, Int>?,
    val hasLabels: Boolean,
    val present: Int,
    val groups: List<Map<String, Int>>,
    val first: Int?,
    val rows: List<List<Int>?>,
    val absentRow: Boolean
)

@Model
class Raw(val ints: IntArray, val shorts: ShortArray?)

@Model
class Cooked(
    val sorted: IntArray,
    val doubled: List<Int>,
    val chars: CharArray,
    val typed: IntArray,
    val shorts: ShortArray?,
    val sum: Int
)

@Model
class Grades(val values: Array<Int>)

@Model
class Graded(
    val last: Int,
    val lastIndex: Int,
    val missing: Int?,
    val doubled: List<Int>,
    val large: List<Int>,
    val sum: Int,
    val max: Int,
    val joined: String,
    val any: Boolean,
    val count: Int,
    val sorted: Array<Int>,
    val reversed: Array<Int>,
    val filled: Array<Int>,
    val squares: Array<Int>,
    val plus: Array<Int>,
    val view: List<Int>,
    val descending: List<Int>,
    val empty: Int
)

@Model
class Words(
    val words: List<String>,
    val numbers: List<Int>,
    val bytes: List<Byte>,
    val text: String,
    val data: ByteArray
)

@Model
class Computed(
    val max: Int?,
    val min: Int?,
    val longest: String,
    val shortest: String?,
    val maxLength: Int,
    val lengthSum: Int,
    val average: Double,
    val reduced: Int,
    val byteSum: Int,
    val firstA: String,
    val lastA: String,
    val noZ: String?,
    val firstBob: Int,
    val lastBob: Int,
    val containsAll: Boolean,
    val count: Int,
    val any: Boolean,
    val distinct: List<Int>,
    val distinctBy: List<String>,
    val flat: List<Char>,
    val known: List<Int>,
    val indexed: List<Int>,
    val early: List<Int>,
    val indexSum: Int,
    val taken: List<Int>,
    val dropped: List<Int>,
    val partition: Pair<List<Int>, List<Int>>,
    val zipped: List<Pair<Int, String>>,
    val zipText: List<String>,
    val grouped: Map<Int, List<String>>,
    val lengths: Map<String, Int>,
    val byLength: Map<Int, String>,
    val chunks: List<List<Int>>,
    val windows: List<List<Int>>,
    val tail: List<Int>,
    val lastTwo: List<Int>,
    val head: List<Int>,
    val intersect: Set<Int>,
    val union: Set<Int>,
    val subtract: Set<Int>,
    val shuffledSize: Int,
    val randomFound: Boolean,
    val changed: List<Int>,
    val shuffled: List<Int>,
    val parts: List<String>,
    val lines: List<String>,
    val bytesList: List<Byte>,
    val built: List<Int>,
    val builtSet: Set<Int>,
    val builtMap: Map<String, Int>,
    val builtText: String,
    val value: Int,
    val longestEntry: String,
    val missing: String
)

@Model
class Readings(val values: Map<String, Int?>)

@Model
class Viewed(
    val sizeAfterPut: Int,
    val remaining: Map<String, Int>,
    val values: List<Int>,
    val orElse: Int?,
    val cache: Map<String, Int?>,
    val got: Int?,
    val scaled: Map<String, Int>,
    val previous: Int,
    val seen: Int
)

@Model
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

@Model
class Couples(
    val couple: Pair<String, Int>,
    val couples: List<Pair<String, Int>>,
    val maybe: Triple<Int, Int, Int>?
)

@Model
class Tuples(
    val couple: Pair<String, Int>,
    val text: String,
    val first: String,
    val equal: Boolean,
    val built: Pair<Int, String>,
    val triple: Triple<Int, String, Boolean>,
    val sum: Int,
    val listed: List<Int>,
    val maybe: Triple<Int, Int, Int>?,
    val found: Boolean,
    val paired: Paired
)

@Model
class Layers(val rows: List<List<Int>>, val tags: Array<Set<String>>?)

@Model
class Nested(
    val rows: List<List<Int>>,
    val text: String,
    val sum: Int,
    val cell: Int,
    val tag: Boolean
)

@Model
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

@Model
class Feed(val values: List<Int>?, val events: Flow<Int>?, val sink: FlowCollector<Int>?)

// A collector of lists of nullable models, which a program fills with lists of models.
@Model
class SpotSink(val sink: FlowCollector<List<Spot?>>)

// A flow of nullable models, which a program returns from a flow of models.
@Model
class SpotFlow(val spots: Flow<Spot?>)

// An input holding nullable models, which a lambda of a program gives.
@Model
class SpotBatch(val spots: List<Spot?>)

// A model holding nullable models of itself, which a program builds from models.
@Model
class Branch(val value: Int, val branches: List<Branch?>)

@Model
class Sums(val values: Int, val events: Int, val produced: Int, val absent: Int)

@Model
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

    override fun fill(bytes: ByteArray, value: Byte, from: Int) {
        bytes.fill(value, from)
    }

    override fun doubled(amount: Int, labels: List<String>?): Int =
        amount * 2 + (labels?.size ?: 0)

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
            names = setOf("a", "b"),
            codes = Array(value) { it + 1 }
        )

    private fun tags(value: Int): List<String>? = if (value > 2) listOf("many") else null

    override fun gridSum(rows: List<List<Int>>): Int = rows.sumOf { it.sum() }

    override fun cube(size: Int): List<List<List<Int>>> =
        List(size) { x -> List(size) { y -> List(size) { z -> x + y + z } } }

    override fun cubeSum(cube: List<List<List<Int>>>): Int =
        cube.sumOf { layer -> layer.sumOf { it.sum() } }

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
        bags.fold(0) { count, bag ->
            count + bag.items.size
        }

    // True when a collector is given, which receives 0 until the count.
    override fun pairUp(
        pair: Pair<String, Int>,
        triples: List<Triple<Int, String, Spot>>,
        maybe: Pair<Int, Int>?
    ): Paired = Paired(
        swapped = pair.second to pair.first,
        pairs = triples.map { [number, name, spot] -> name to number + spot.x },
        absent = maybe,
        nested = Spot(1, 2) to listOf(pair.second)
    )

    override fun joined(separator: String, vararg parts: String): String =
        parts.joinToString(separator)

    override fun summed(vararg values: Int): Int = values.sum()

    override fun primitiveArrays(
        ints: IntArray,
        flags: BooleanArray?,
        grid: List<DoubleArray>,
        letters: CharArray
    ): Primitived = Primitived(
        ints = ints.reversedArray(),
        longs = longArrayOf(ints.sum().toLong()),
        flags = flags,
        total = grid.sumOf { it.sum() },
        letters = letters
    )

    override fun presentSpots(make: (Int) -> List<Spot?>): Int = make(2).count { it != null }

    override fun pairedSpots(make: (Int) -> Pair<List<Spot?>, Int>): Int =
        make(3).let { [spots, extra] -> spots.count { it != null } + extra }

    override fun batchedSpots(make: (Int) -> SpotBatch): Int = make(4).spots.sumOf { it?.x ?: 0 }

    override suspend fun countSpots(spots: Flow<Spot?>): Int =
        spots.fold(0) { count, spot ->
            if (spot != null) count + spot.y else count
        }

    override fun batches(make: (Int) -> List<SpotBatch?>): Int =
        make(5).sumOf { batch -> batch?.spots?.sumOf { it?.x ?: 0 } ?: 0 }

    override fun pairedBatch(make: (Int) -> Pair<SpotBatch?, Int>): Int =
        make(6).let { [batch, extra] -> (batch?.spots?.sumOf { it?.y ?: 0 } ?: 0) + extra }

    override fun sumBranches(branch: Branch): Int =
        branch.value + branch.branches.sumOf { it?.let(::sumBranches) ?: 0 }

    override fun listing(names: Set<String>, prices: Map<String, Int>): String =
        names.joinToString(",") + "|" + prices.entries.joinToString(",") { "${it.key}=${it.value}" }

    override fun echoOptionals(
        labels: Map<String, Int>?,
        maps: List<Map<String, Int>>,
        spots: List<Spot?>,
        rows: List<List<Int>?>,
        pairs: List<Pair<Int, String>?>,
        labeled: Labeled?
    ): Optioned = Optioned(
        labels = labels,
        maps = maps,
        spots = spots,
        rows = rows,
        pairs = pairs,
        labeled = labeled,
        nested = mapOf("a" to mapOf(1 to "x"))
    )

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
class CollectionClientService

@ClientEnvironment(CollectionClientService::class)
interface CollectionClientEnvironment
