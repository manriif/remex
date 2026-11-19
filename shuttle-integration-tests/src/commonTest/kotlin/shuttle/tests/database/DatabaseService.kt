package shuttle.tests.database

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.fold
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.FunctionTransfer
import shuttle.annotation.HandleBinding
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ResourceBinding
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.handle.ServerHandle
import shuttle.resource.ResourceHandle

// The resource as shared code names it. Only the server knows its concrete type.
interface Connection

// The concrete resource, which tells when it is closed.
class DatabaseConnection(
    val name: String,
    private val onClose: () -> Unit = {}
) : AutoCloseable {

    val closed = CompletableDeferred<Unit>()

    override fun close() {
        onClose()
        val _ = closed.complete(Unit)
    }
}

@FunctionInput
class Query(val connection: ResourceHandle<Connection>, val sql: String)

// A handle below the top of an input, and one in an output model.
@FunctionInput
class Statement(val query: Query, val times: Int)

@FunctionTransfer
class Session(val connection: ResourceHandle<Connection>, val name: String)

@FunctionOutput
class Found(val connection: ResourceHandle<Connection>?)

@FunctionOutput
class Pooled(val names: List<String>, val connections: List<ResourceHandle<Connection>>)

// A namespace, which crosses nothing, and handles, objects the server owns that never leave it.
object Catalog

// Members of markers are called on them, like extensions.
interface Registry {

    fun count(): Int
}

interface Volume {

    val label: String
}

// The concrete objects. A volume is closeable, but Shuttle never closes a handle.
class DiskRegistry(val disks: MutableList<Disk>)

class Disk(val name: String, val size: Int) : AutoCloseable {

    var closed = false

    override fun close() {
        closed = true
    }
}

@FunctionInput
class Lookup(val registry: ServerHandle<Registry>, val name: String)

@FunctionOutput
class Volumes(val all: List<ServerHandle<Volume>>, val largest: ServerHandle<Volume>?)

@Service(
    id = "test.DatabaseService",
    resources = [Connection::class],
    handles = [Registry::class, Volume::class]
)
interface DatabaseService {

    fun connect(value: String): Session

    fun run(query: Query, times: Int): Int

    suspend fun connectAll(count: Int, sink: FlowCollector<Session>)

    suspend fun names(sessions: Flow<Session>): String

    fun measure(query: Query?, otherwise: Int): Int

    fun find(value: String): Found

    fun poolAll(
        connections: List<Connection>,
        spare: Map<String, Connection?>
    ): Pooled

    fun Registry.find(name: String): Volume

    fun Registry.volumes(): Volumes

    val Catalog.registry: Registry

    fun open(name: String): Connection

    fun Connection.name(): String

    fun Volume.size(): Int

    // Synthesized models: a receiver beside a parameter, nullable and generic types.
    fun Connection.query(sql: String): Int

    fun nameOr(connection: Connection?, fallback: String): String

    fun Registry.lookup(name: String): Volume?

    suspend fun sizes(registry: Registry, names: List<String>): Map<String, Int>

    // Markers in collections, pairs and flows, which the server takes and gives as bound.
    fun Registry.disks(): List<Volume>

    fun largest(volumes: List<Volume>): Pair<Volume, Int>

    fun Registry.listed(): Flow<Volume>

    // Index operators on a handle, like on a Kotlin list.
    operator fun Registry.get(index: Int): Volume

    operator fun Registry.set(index: Int, volume: Volume)
}

@ProgramInput
class Name(val value: String)

@ProgramInput
class Use(val connection: ResourceHandle<Connection>)

@ProgramOutput
class Named(val name: String)

@ProgramOutput
class Opened(val connection: ResourceHandle<Connection>)

// Handles in the elements of a client collector and of a client flow.
@ProgramInput
class Collect(val count: Int, val opened: FlowCollector<Opened>)

@ProgramInput
class Uses(val uses: Flow<Use>)

@ProgramInput
class Handles(val connections: List<ResourceHandle<Connection>>)

@ProgramOutput
class Handled(val first: String, val connections: List<ResourceHandle<Connection>>)

@ProgramInput
class MaybeUse(val connection: ResourceHandle<Connection>?)

@ProgramOutput
class MaybeOpened(val connection: ResourceHandle<Connection>?)

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

// Keeps every connection it opens, so tests can see which ones are closed.
@ServerService(
    DatabaseService::class,
    resources = [ResourceBinding(Connection::class, DatabaseConnection::class)],
    handles = [
        HandleBinding(Registry::class, DiskRegistry::class),
        HandleBinding(Volume::class, Disk::class)
    ]
)
class DatabaseServerService {

    val opened = mutableListOf<DatabaseConnection>()
    val closedOrder = mutableListOf<String>()

    val disks = DiskRegistry(mutableListOf(Disk("a", 1), Disk("b", 3)))

    override fun registry(receiver: Catalog): DiskRegistry = disks

    override fun count(receiver: DiskRegistry): Int = receiver.disks.size

    override fun label(receiver: Disk): String = "disk ${receiver.name}"

    override fun find(receiver: DiskRegistry, name: String): Disk =
        receiver.disks.first { it.name == name }

    override fun size(receiver: Disk): Int = receiver.size

    override fun lookup(receiver: DiskRegistry, name: String): Disk? =
        receiver.disks.firstOrNull { it.name == name }

    override suspend fun sizes(registry: DiskRegistry, names: List<String>): Map<String, Int> =
        names.associateWith { name -> registry.disks.first { it.name == name }.size }

    override fun disks(receiver: DiskRegistry): List<Disk> = receiver.disks

    override fun largest(volumes: List<Disk>): Pair<Disk, Int> =
        volumes.maxBy { it.size }.let { it to it.size }

    override fun listed(receiver: DiskRegistry): Flow<Disk> = receiver.disks.asFlow()

    override fun get(receiver: DiskRegistry, index: Int): Disk = receiver.disks[index]

    override fun set(receiver: DiskRegistry, index: Int, volume: Disk) {
        receiver.disks[index] = volume
    }

    override fun volumes(receiver: DiskRegistry): Volumes = Volumes(
        all = receiver.disks.map { it.asHandle() },
        largest = receiver.disks.maxByOrNull { it.size }?.asHandle()
    )

    override fun open(name: String): DatabaseConnection =
        DatabaseConnection(name) { closedOrder += name }.also(opened::add)

    override fun name(receiver: DatabaseConnection): String = receiver.name

    override fun query(receiver: DatabaseConnection, sql: String): Int = sql.length

    override fun connect(value: String): Session = Session(open(value).asHandle(), value)

    override fun run(query: Query, times: Int): Int =
        query.sql.length * times + query.connection.resource.name.length

    override suspend fun connectAll(count: Int, sink: FlowCollector<Session>) {
        repeat(count) { sink.emit(connect("db$it")) }
    }

    override fun poolAll(
        connections: List<DatabaseConnection>,
        spare: Map<String, DatabaseConnection?>
    ): Pooled = Pooled(
        names = (connections + spare.values).map { it?.name ?: "-" },
        connections = connections.reversed().map { it.asHandle() }
    )

    override fun nameOr(connection: DatabaseConnection?, fallback: String): String =
        connection?.name ?: fallback

    override fun measure(query: Query?, otherwise: Int): Int =
        query?.let { it.sql.length + it.connection.resource.name.length } ?: otherwise

    override fun find(value: String): Found = Found(value.takeIf { it.isNotEmpty() }?.let {
        open(it).asHandle()
    })

    override suspend fun names(sessions: Flow<Session>): String =
        sessions.fold("") { names, session ->
            names + session.connection.resource.name
        }
}

@ServerEnvironment(DatabaseServerService::class)
interface DatabaseServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(DatabaseService::class)
class DatabaseClientService

@ClientEnvironment(DatabaseClientService::class)
interface DatabaseClientEnvironment
