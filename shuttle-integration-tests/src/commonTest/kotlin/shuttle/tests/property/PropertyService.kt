package shuttle.tests.property

import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.HandleBinding
import shuttle.annotation.ResourceBinding
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// A namespace, like SQLite in Ksqlite.
object Settings

// A handle reading like its parent marker, like a Ksqlite Buffer reads like a ReadableBuffer.
interface Readable {

    fun read(): Int
}

// A handle whose member is a var.
interface Counter : Readable {

    var count: Int
}

// A resource reading like the handle it extends, like a Ksqlite Buffer.
interface Tape : Readable {

    fun rewind()
}

@Service(
    id = "test.PropertyService",
    resources = [Tape::class],
    handles = [Readable::class, Counter::class]
)
interface PropertyService {

    var limit: Long

    var Settings.label: String

    fun counter(): Counter

    fun tape(value: Int): Tape

    fun twice(readable: Readable): Int

    fun same(tape: Tape): Tape

    fun reading(value: Int): Readable

    fun readable(tape: Tape): Readable
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

open class ServerReadable(val value: Int)

class ServerCounter(var count: Int) : ServerReadable(100)

// A handle equal to another holding the same value, like a data class.
class ValueReadable(value: Int) : ServerReadable(value) {

    override fun equals(other: Any?): Boolean = other is ValueReadable && other.value == value

    override fun hashCode(): Int = value
}

class ServerTape(value: Int) : ServerReadable(value), AutoCloseable {

    override fun close() = Unit
}

// A var without receiver is implemented as one. With a receiver, it is a getter and a setter
// taking it, like a function of the service body.
@ServerService(
    PropertyService::class,
    resources = [ResourceBinding(Tape::class, ServerTape::class)],
    handles = [
        HandleBinding(Readable::class, ServerReadable::class),
        HandleBinding(Counter::class, ServerCounter::class)
    ]
)
class PropertyServerService {

    private var label = "none"
    private val counter = ServerCounter(0)

    override var limit: Long = 0

    override fun label(receiver: Settings): String = label

    override fun label(receiver: Settings, value: String) {
        label = value
    }

    override fun counter(): ServerCounter = counter

    override fun read(receiver: ServerReadable): Int = receiver.value

    override fun count(receiver: ServerCounter): Int = receiver.count

    override fun count(receiver: ServerCounter, value: Int) {
        receiver.count = value
    }

    override fun tape(value: Int): ServerTape = ServerTape(value)

    override fun twice(readable: ServerReadable): Int = readable.value * 2

    override fun rewind(receiver: ServerTape) = Unit

    override fun same(tape: ServerTape): ServerTape = tape

    override fun reading(value: Int): ServerReadable = ValueReadable(value)

    override fun readable(tape: ServerTape): ServerReadable = tape
}

@ServerEnvironment(PropertyServerService::class)
interface PropertyServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(PropertyService::class)
class PropertyClientService

@ClientEnvironment(PropertyClientService::class)
interface PropertyClientEnvironment
