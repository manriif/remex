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

package remex.tests.generic

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import remex.annotation.ClientCallback
import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.Defaulted
import remex.annotation.Model
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// A page of any element, each use giving the element its type.
@Model
class Page<T>(val items: List<T>, val next: String?)

@Model
class User(val name: String, val age: Int)

// A generic model crossing both ways.
@Model
class Box<T>(val value: T)

// Two type parameters.
@Model
class Entry<K, V>(val key: K, val value: V)

// A field typed by a nullable type parameter, absent or holding a value of the argument.
@Model
class Link<T>(val value: T, val next: T?)

// A generic model holding a list of itself.
@Model
class Tree<T>(val value: T, val children: List<Tree<T>>)

// A generic model holding itself with type arguments that name none of its type parameters.
@Model
class Fixed<T>(val value: T, val ints: List<Fixed<Int>>)

// Models holding a list of themselves, which cross both ways.
@Model
class Node(val value: Int, val children: List<Node>)

// A value a generic function holds, made of several leaves.
@Model
class Point(val x: Int, val y: Int)

@Model
class Twig<T>(val value: T, val twigs: List<Twig<T>>)

// A list of values of a nullable type parameter.
@Model
class Bag<T>(val items: List<T?>)

// A generic model a function only takes.
@Model
class Filter<T>(val value: T, val limit: Int, val other: T?)

// A generic model with defaults, which a program may leave out.
@Model
@Defaulted
class Request<T>(val value: T, val times: Int = 2, val other: T? = null)

// A generic model with a default, crossing both ways.
@Model
class Sized<T>(val value: T, val size: Int = 1)

// A namespace, like SQLite in Ksqlite.
object Shelf

// A callback of the client that a program passes on.
@Model
class Check(val value: Int, val check: suspend (Int) -> Boolean)

// A sealed value, one leaf that takes the null itself.
@Model
sealed interface Token {

    @Model
    class Word(val text: String) : Token

    @Model
    data object Stop : Token
}

// A program model holding a list of itself, which a program takes.
@Model
class Shoot(val value: Int, val shoots: List<Shoot>)

@Model
class Forest(val shoots: List<Shoot>)

// A generic model a program returns.
@Model
class Summary<T>(val first: T, val count: Int)

// A generic model a program takes.
@Model
class Query<T>(val value: T, val limit: Int)

// A generic model a program takes and returns.
@Model
class Slot<T>(val value: T, val label: String)

@Service(id = "test.GenericService")
interface GenericService {

    fun users(after: String? = null): Page<User>

    fun tags(): Page<String>

    fun pages(): Page<Page<Int>>

    fun boxed(value: Int): Box<Int>

    fun unbox(box: Box<String>): String

    fun entry(): Entry<String, User>

    fun maybe(empty: Boolean): Page<Int>?

    fun nullableTags(): Page<String?>

    fun boxes(values: List<Box<Int>>): List<Box<Int>>

    fun linked(value: Int, next: Int?): Link<Int>

    fun relink(link: Link<Int>): Link<Int>

    fun nullableLink(value: String?, next: String?): Link<String?>

    fun boxLink(empty: Boolean): Link<Box<Int>>

    fun tree(depth: Int): Tree<Int>

    fun fixed(value: String): Fixed<String>

    fun weigh(node: Node): Int

    fun count(twig: Twig<Int>): Int

    // The values of the bag that are not null.
    fun countBag(bag: Bag<String>): Int

    fun bagged(): Bag<String>

    fun countTokens(bag: Bag<Token>): Int

    fun tokens(): Bag<Token>

    fun countNullables(bag: Bag<String?>): Int

    fun nullables(): Bag<String?>

    fun linkToken(value: Token, next: Token?): Link<Token>

    fun nextToken(link: Link<Token>): Token?

    // Generic functions, whose callers give the adapter of each type argument. The server holds
    // their values without knowing their types.
    fun <T> echo(value: T): T

    fun <T> repeat(value: T, times: Int): List<T>

    fun <T> firstOrNull(values: List<T>): T?

    fun <T> wrap(value: T): Box<T>

    fun <T> open(box: Box<T>): T

    fun <T> gather(count: Int, item: (Int) -> T): List<T>

    // The items the lambda gives, like mapNotNull.
    fun <T> gatherNotNull(count: Int, item: (Int) -> T?): List<T>

    // Calls the action with each value, like forEach.
    fun <T> each(values: List<T>, action: (T) -> Unit)

    // Calls the action with each value, then with null.
    fun <T> eachThenNull(values: List<T>, action: (T?) -> Unit)

    // The first value that is not null.
    fun <T> firstPresent(values: List<T?>): T?

    // Two type parameters, like zip then toMap.
    fun <K, V> associate(keys: List<K>, values: List<V>): Map<K, V>

    fun <K, V> entryOf(key: K, value: V): Entry<K, V>

    fun <A, B> swap(pair: Pair<A, B>): Pair<B, A>

    // A generic model holding a list of itself.
    fun <T> countTwigs(twig: Twig<T>): Int

    // Null when empty.
    fun <T> maybeWrap(value: T, empty: Boolean): Box<T>?

    // How many values are equal to the value.
    fun <T> occurrences(values: List<T>, value: T): Int

    // The keys whose value is present.
    fun <T> presentKeys(values: Map<String, T?>): List<String>

    // Only a lambda holds the type parameter.
    fun <T> consume(supply: () -> T)

    // The values of the boxes, like map { it.value }.
    fun <T> openAll(boxes: List<Box<T>>): List<T>

    fun <K, V> pairsToMap(pairs: List<Pair<K, V>>): Map<K, V>

    fun describeFilter(filter: Filter<String>): String

    // The value, emitted the given number of times.
    fun <T> stream(value: T, times: Int): Flow<T>

    // Receivers, like Kotlin extensions.
    fun <T> T.twice(): List<T>

    fun <T> List<T>.secondOrNull(): T?

    fun <T> Int.filled(value: T): List<T>

    fun <T> Shelf.store(value: T): Box<T>

    // Defaults, which the server computes when a program leaves them out.
    fun <T> pad(value: T, count: Int = 2): List<T>

    fun <T> duo(first: T, second: T = first): List<T>

    fun <T> withOther(value: T, other: T? = null): List<T?>

    // The value the given number of times, then the other one.
    fun <T> serve(request: Request<T>): List<T?>

    fun <T> resize(sized: Sized<T>, by: Int): Sized<T>

    // Callbacks of the client, which take and give values of the type parameter.
    suspend fun <T> confirmValue(value: T, @ClientCallback check: suspend (T) -> Boolean): T?

    suspend fun <T> prefer(first: T, second: T?, @ClientCallback choose: suspend (T, T?) -> T?): T?

    // The size of the list, after calling the visitor with each value when there is one.
    suspend fun <T> visit(
        values: List<T>,
        @ClientCallback visitor: (suspend (T) -> Unit)? = null
    ): Int

    // A flow and a lambda of a receiver.
    fun <T> T.repeated(times: Int = 2): Flow<T>

    fun <T> T.iterate(times: Int, step: (T) -> T): T
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

@ServerService(GenericService::class)
class GenericServerService {

    override fun users(after: String?): Page<User> = if (after == null) {
        Page(listOf(User("Ada", 36), User("Bob", 17)), next = "b")
    } else {
        Page(listOf(User("Cy", 52)), next = null)
    }

    override fun tags(): Page<String> = Page(listOf("a", "b"), next = null)

    override fun pages(): Page<Page<Int>> =
        Page(listOf(Page(listOf(1, 2), null), Page(listOf(3), "x")), next = null)

    override fun boxed(value: Int): Box<Int> = Box(value)

    override fun unbox(box: Box<String>): String = box.value

    override fun entry(): Entry<String, User> = Entry("ada", User("Ada", 36))

    override fun maybe(empty: Boolean): Page<Int>? = if (empty) null else Page(listOf(1), null)

    override fun nullableTags(): Page<String?> = Page(listOf("a", null), next = null)

    override fun boxes(values: List<Box<Int>>): List<Box<Int>> = values.map { Box(it.value * 2) }

    override fun linked(value: Int, next: Int?): Link<Int> = Link(value, next)

    // The next value first, then the value as the next one.
    override fun relink(link: Link<Int>): Link<Int> = Link(link.next ?: -1, link.value)

    override fun nullableLink(value: String?, next: String?): Link<String?> = Link(value, next)

    override fun boxLink(empty: Boolean): Link<Box<Int>> =
        Link(Box(1), if (empty) null else Box(2))

    // A tree of the given depth holds one tree of each lower depth.
    override fun tree(depth: Int): Tree<Int> = Tree(depth, List(depth) { tree(it) })

    override fun fixed(value: String): Fixed<String> = Fixed(value, listOf(Fixed(1, emptyList())))

    override fun weigh(node: Node): Int = node.value + node.children.sumOf { weigh(it) }

    override fun count(twig: Twig<Int>): Int = 1 + twig.twigs.sumOf { count(it) }

    override fun countBag(bag: Bag<String>): Int = bag.items.count { it != null }

    override fun bagged(): Bag<String> = Bag(listOf("a", null))

    override fun countTokens(bag: Bag<Token>): Int = bag.items.count { it != null }

    override fun tokens(): Bag<Token> = Bag(listOf(Token.Word("a"), null, Token.Stop))

    override fun countNullables(bag: Bag<String?>): Int = bag.items.count { it != null }

    override fun nullables(): Bag<String?> = Bag(listOf("a", null))

    override fun linkToken(value: Token, next: Token?): Link<Token> = Link(value, next)

    override fun nextToken(link: Link<Token>): Token? = link.next

    override fun <T> echo(value: T): T = value

    override fun <T> repeat(value: T, times: Int): List<T> = List(times) { value }

    override fun <T> firstOrNull(values: List<T>): T? = values.firstOrNull()

    override fun <T> wrap(value: T): Box<T> = Box(value)

    override fun <T> open(box: Box<T>): T = box.value

    override fun <T> gather(count: Int, item: (Int) -> T): List<T> = List(count, item)

    override fun <T> gatherNotNull(count: Int, item: (Int) -> T?): List<T> =
        List(count, item).filterNotNull()

    override fun <T> each(values: List<T>, action: (T) -> Unit) = values.forEach(action)

    override fun <T> eachThenNull(values: List<T>, action: (T?) -> Unit) {
        values.forEach(action)
        action(null)
    }

    override fun <T> firstPresent(values: List<T?>): T? = values.firstOrNull { it != null }

    override fun <K, V> associate(keys: List<K>, values: List<V>): Map<K, V> =
        keys.zip(values).toMap()

    override fun <K, V> entryOf(key: K, value: V): Entry<K, V> = Entry(key, value)

    override fun <A, B> swap(pair: Pair<A, B>): Pair<B, A> = pair.second to pair.first

    override fun <T> countTwigs(twig: Twig<T>): Int = 1 + twig.twigs.sumOf { countTwigs(it) }

    override fun <T> maybeWrap(value: T, empty: Boolean): Box<T>? = if (empty) null else Box(value)

    override fun <T> occurrences(values: List<T>, value: T): Int = values.count { it == value }

    override fun <T> presentKeys(values: Map<String, T?>): List<String> =
        values.filterValues { it != null }.keys.toList()

    override fun <T> consume(supply: () -> T) {
        val _ = supply()
    }

    override fun <T> openAll(boxes: List<Box<T>>): List<T> = boxes.map { it.value }

    override fun <K, V> pairsToMap(pairs: List<Pair<K, V>>): Map<K, V> = pairs.toMap()

    override fun <T> stream(value: T, times: Int): Flow<T> = flow { repeat(times) { emit(value) } }

    override fun describeFilter(filter: Filter<String>): String =
        "${filter.value},${filter.limit},${filter.other}"

    override fun <T> twice(receiver: T): List<T> = listOf(receiver, receiver)

    override fun <T> secondOrNull(receiver: List<T>): T? = receiver.getOrNull(1)

    override fun <T> filled(receiver: Int, value: T): List<T> = List(receiver) { value }

    override fun <T> store(receiver: Shelf, value: T): Box<T> = Box(value)

    override fun <T> pad(value: T, count: Int): List<T> = List(count) { value }

    override fun <T> duo(first: T, second: T): List<T> = listOf(first, second)

    override fun <T> withOther(value: T, other: T?): List<T?> = listOf(value, other)

    override fun <T> serve(request: Request<T>): List<T?> =
        List(request.times) { request.value } + request.other

    override fun <T> resize(sized: Sized<T>, by: Int): Sized<T> =
        Sized(sized.value, sized.size + by)

    override suspend fun <T> confirmValue(value: T, check: suspend (T) -> Boolean): T? =
        value.takeIf { check(it) }

    override suspend fun <T> prefer(first: T, second: T?, choose: suspend (T, T?) -> T?): T? =
        choose(first, second)

    override suspend fun <T> visit(values: List<T>, visitor: (suspend (T) -> Unit)?): Int {
        values.forEach { visitor?.invoke(it) }
        return values.size
    }

    override fun <T> repeated(receiver: T, times: Int): Flow<T> =
        flow { repeat(times) { emit(receiver) } }

    override fun <T> iterate(receiver: T, times: Int, step: (T) -> T): T =
        (1..times).fold(receiver) { value, _ ->
            step(value)
        }
}

@ServerEnvironment(GenericServerService::class)
interface GenericServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(GenericService::class)
class GenericClientService

@ClientEnvironment(GenericClientService::class)
interface GenericClientEnvironment
