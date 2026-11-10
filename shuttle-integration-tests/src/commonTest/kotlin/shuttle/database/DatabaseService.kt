package shuttle.database

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.fold
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.FunctionTransfer
import shuttle.annotation.HandleBinding
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.Property
import shuttle.annotation.ResourceBinding
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.handle.ServerHandle
import shuttle.resource.ResourceHandle

// The resource as shared code names it. Only the server knows its concrete type.
interface Connection

// The concrete resource, which tells when it is closed.
class DatabaseConnection(val name: String) : AutoCloseable {

    val closed = CompletableDeferred<Unit>()

    override fun close() {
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

// Handles in flow elements, emitted by a server function and read by another.
@FunctionInput
class Connecting(val count: Int, val sink: FlowCollector<Session>)

@FunctionInput
class Sessions(val sessions: Flow<Session>)

// Nullable handles: a field, a nested nullable model holding one, and an output field.
@FunctionInput
class Maybe(val connection: ResourceHandle<Connection>?, val fallback: String)

@FunctionInput
class Optionally(val query: Query?, val otherwise: Int)

@FunctionOutput
class Found(val connection: ResourceHandle<Connection>?)

// Handles sit in collections and maps, nullable ones too.
@FunctionInput
class Pool(
    val connections: List<ResourceHandle<Connection>>,
    val spare: Map<String, ResourceHandle<Connection>?>
)

@FunctionOutput
class Pooled(val names: List<String>, val connections: List<ResourceHandle<Connection>>)

// A namespace, which crosses nothing, and handles, objects the server owns that never leave it.
object Catalog

interface Registry

interface Volume

// The concrete objects. A volume is closeable, but Shuttle never closes a handle.
class DiskRegistry(val disks: List<Disk>)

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
    functions = [
        Function("open", String::class, Connection::class),
        Function("connect", String::class, Session::class),
        Function("run", Statement::class, Int::class),
        Function("connectAll", Connecting::class, Unit::class, suspend = true),
        Function("names", Sessions::class, String::class, suspend = true),
        Function("nameOr", Maybe::class, String::class),
        Function("measure", Optionally::class, Int::class),
        Function("find", String::class, Found::class),
        Function("poolAll", Pool::class, Pooled::class)
    ],
    extensions = [
        Function("name", Connection::class, String::class),
        Function("query", Query::class, Int::class),
        Function("find", Lookup::class, Volume::class),
        Function("size", Volume::class, Int::class),
        Function("volumes", Registry::class, Volumes::class)
    ],
    properties = [Property("registry", Catalog::class, Registry::class)],
    resources = [Connection::class],
    handles = [Registry::class, Volume::class]
)
interface DatabaseService {

    // Experiment: functions declared in the service body, with Kotlin nullability and generics.
    fun Registry.lookup(name: String): Volume?

    suspend fun sizes(registry: Registry, names: List<String>): Map<String, Int>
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

    val disks = DiskRegistry(listOf(Disk("a", 1), Disk("b", 3)))

    override fun Catalog.registry(): DiskRegistry = disks

    override fun find(registry: DiskRegistry, name: String): Disk =
        registry.disks.first { it.name == name }

    override fun size(value: Disk): Int = value.size

    override fun DiskRegistry.lookup(name: String): Disk? = disks.firstOrNull { it.name == name }

    override suspend fun sizes(registry: DiskRegistry, names: List<String>): Map<String, Int> =
        names.associateWith { name -> registry.disks.first { it.name == name }.size }

    override fun volumes(value: DiskRegistry): Volumes = Volumes(
        all = value.disks.map { it.asHandle() },
        largest = value.disks.maxByOrNull { it.size }?.asHandle()
    )

    override fun open(value: String): DatabaseConnection =
        DatabaseConnection(value).also(opened::add)

    override fun name(value: DatabaseConnection): String = value.name

    override fun query(connection: DatabaseConnection, sql: String): Int = sql.length

    override fun connect(value: String): Session = Session(open(value).asHandle(), value)

    override fun run(query: Query, times: Int): Int =
        query.sql.length * times + query.connection.resource.name.length

    override suspend fun connectAll(count: Int, sink: FlowCollector<Session>) {
        repeat(count) { sink.emit(connect("db$it")) }
    }

    override fun poolAll(
        connections: List<ResourceHandle<Connection>>,
        spare: Map<String, ResourceHandle<Connection>?>
    ): Pooled = Pooled(
        names = (connections + spare.values).map { it?.resource?.name ?: "-" },
        connections = connections.reversed()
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
abstract class DatabaseClientService

@ClientEnvironment(DatabaseClientService::class)
interface DatabaseClientEnvironment
