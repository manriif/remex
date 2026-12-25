@file:Suppress("unused")

package remex.tests.session

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.FlowCollector
import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.ResourceBinding
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// What a program holds while it waits on the server.
interface Lease

@Service(id = "test.SessionService", resources = [Lease::class])
interface SessionService {

    fun lease(): Lease

    // The same lease at each call.
    fun shared(): Lease

    // Waits until its program is cancelled.
    suspend fun hold(lease: Lease): Int

    // Counts up from start until its collector stops.
    suspend fun count(lease: Lease, start: Int, collector: FlowCollector<Int>)

    fun echo(value: Int): Int
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

class ServerLease : AutoCloseable {

    val closed = CompletableDeferred<Unit>()

    override fun close() {
        val _ = closed.complete(Unit)
    }
}

@ServerService(
    SessionService::class,
    resources = [ResourceBinding(Lease::class, ServerLease::class)]
)
class SessionServerService {

    val leases = mutableListOf<ServerLease>()
    val common = ServerLease()
    val held = CompletableDeferred<Unit>()

    override fun lease(): ServerLease = ServerLease().also(leases::add)

    override fun shared(): ServerLease = common

    override suspend fun hold(lease: ServerLease): Int {
        val _ = held.complete(Unit)
        awaitCancellation()
    }

    override suspend fun count(lease: ServerLease, start: Int, collector: FlowCollector<Int>) {
        var value = start

        while (true) {
            collector.emit(value++)
        }
    }

    override fun echo(value: Int): Int = value
}

@ServerEnvironment(SessionServerService::class)
interface SessionServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(SessionService::class)
class SessionClientService

@ClientEnvironment(SessionClientService::class)
interface SessionClientEnvironment
