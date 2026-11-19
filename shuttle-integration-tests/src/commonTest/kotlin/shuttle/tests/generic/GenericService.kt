package shuttle.tests.generic

import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.FunctionOutput
import shuttle.annotation.FunctionTransfer
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ProgramTransfer
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// A page of any element, each use giving the element its type.
@FunctionOutput
class Page<T>(val items: List<T>, val next: String?)

@FunctionOutput
class User(val name: String, val age: Int)

// A generic model crossing both ways.
@FunctionTransfer
class Box<T>(val value: T)

// Two type parameters.
@FunctionOutput
class Entry<K, V>(val key: K, val value: V)

// A field typed by a nullable type parameter, absent or holding a value of the argument.
@FunctionTransfer
class Link<T>(val value: T, val next: T?)

// A generic model holding a list of itself.
@FunctionOutput
class Tree<T>(val value: T, val children: List<Tree<T>>)

// Models holding a list of themselves, which cross both ways.
@FunctionTransfer
class Node(val value: Int, val children: List<Node>)

@FunctionTransfer
class Twig<T>(val value: T, val twigs: List<Twig<T>>)

// A program model holding a list of itself, which a program takes.
@ProgramTransfer
class Shoot(val value: Int, val shoots: List<Shoot>)

@ProgramInput
class Forest(val shoots: List<Shoot>)

// A generic model a program returns.
@ProgramOutput
class Summary<T>(val first: T, val count: Int)

// A generic model a program takes.
@ProgramInput
class Query<T>(val value: T, val limit: Int)

// A generic model a program takes and returns.
@ProgramTransfer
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

    fun weigh(node: Node): Int

    fun count(twig: Twig<Int>): Int

    // Generic functions, whose callers give the adapter of each type argument. The server holds
    // their values without knowing their types.
    fun <T> echo(value: T): T

    fun <T> repeat(value: T, times: Int): List<T>

    fun <T> firstOrNull(values: List<T>): T?

    fun <T> wrap(value: T): Box<T>

    fun <T> open(box: Box<T>): T

    fun <T> gather(count: Int, item: (Int) -> T): List<T>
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

    override fun weigh(node: Node): Int = node.value + node.children.sumOf { weigh(it) }

    override fun count(twig: Twig<Int>): Int = 1 + twig.twigs.sumOf { count(it) }

    override fun <T> echo(value: T): T = value

    override fun <T> repeat(value: T, times: Int): List<T> = List(times) { value }

    override fun <T> firstOrNull(values: List<T>): T? = values.firstOrNull()

    override fun <T> wrap(value: T): Box<T> = Box(value)

    override fun <T> open(box: Box<T>): T = box.value

    override fun <T> gather(count: Int, item: (Int) -> T): List<T> = List(count, item)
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
