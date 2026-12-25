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

package remex.tests.database

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.fold
import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.HandleBinding
import remex.annotation.Model
import remex.annotation.ResourceBinding
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.handle.ResourceHandle
import remex.handle.ServerHandle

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

@Model
class Query(val connection: ResourceHandle<Connection>, val sql: String)

// A handle below the top of an input, and one in an output model.
@Model
class Statement(val query: Query, val times: Int)

@Model
class Session(val connection: ResourceHandle<Connection>, val name: String)

@Model
class Found(val connection: ResourceHandle<Connection>?)

@Model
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

// The concrete objects. A volume is closeable, but Remex never closes a handle.
class DiskRegistry(val disks: MutableList<Disk>)

class Disk(val name: String, val size: Int) : AutoCloseable {

    var closed = false

    override fun close() {
        closed = true
    }
}

@Model
class Lookup(val registry: ServerHandle<Registry>, val name: String)

@Model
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

    // Generic functions of a resource and of a handle, like a query that maps its rows.
    fun <T> Connection.select(count: Int, row: (Int) -> T): List<T>

    fun <T> Connection.tagged(value: T): Pair<String, T>

    fun <T> Volume.paired(value: T): Pair<Int, T>
}

@Model
class Name(val value: String)

@Model
class Use(val connection: ResourceHandle<Connection>)

@Model
class Named(val name: String)

@Model
class Opened(val connection: ResourceHandle<Connection>)

// Handles in the elements of a client collector and of a client flow.
@Model
class Collect(val count: Int, val opened: FlowCollector<Opened>)

@Model
class Uses(val uses: Flow<Use>)

@Model
class Handles(val connections: List<ResourceHandle<Connection>>)

@Model
class Handled(val first: String, val connections: List<ResourceHandle<Connection>>)

@Model
class MaybeUse(val connection: ResourceHandle<Connection>?)

@Model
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

    override fun <T> select(receiver: DatabaseConnection, count: Int, row: (Int) -> T): List<T> =
        List(count) { row(it + receiver.name.length) }

    override fun <T> tagged(receiver: DatabaseConnection, value: T): Pair<String, T> =
        receiver.name to value

    override fun <T> paired(receiver: Disk, value: T): Pair<Int, T> = receiver.size to value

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
