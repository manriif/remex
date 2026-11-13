package shuttle.generic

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
