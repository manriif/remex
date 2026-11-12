package shuttle.property

import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.HandleBinding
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

@Service(id = "test.PropertyService", handles = [Readable::class, Counter::class])
interface PropertyService {

    var limit: Long

    var Settings.label: String

    fun counter(): Counter
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

open class ServerReadable(val value: Int)

class ServerCounter(var count: Int) : ServerReadable(100)

// A var without receiver is implemented as one. With a receiver, it is a getter and a setter
// taking it, like a function of the service body.
@ServerService(
    PropertyService::class,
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
