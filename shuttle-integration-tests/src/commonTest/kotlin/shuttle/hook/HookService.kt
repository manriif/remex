package shuttle.hook

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.HandleBinding
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ResourceBinding
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.resource.ResourceHandle

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// A connection whose changes the client observes while it keeps using it, like a SQLite update
// hook.
interface Channel {

    fun send(value: Int)

    fun updates(): Flow<Int>

    val log: Log
}

// A handle of a channel with its own flow, like the write-ahead log of a Ksqlite connection.
interface Log {

    fun entries(): Flow<Int>
}

// A flow a program returns, from a channel it takes.
@ProgramOutput
class Entries(val values: Flow<Int>)

@ProgramInput
class Opened(val channel: ResourceHandle<Channel>)

// A namespace with its own flow, like SQLite.logs() in Ksqlite.
object Hub

@Service(id = "test.HookService", resources = [Channel::class], handles = [Log::class])
interface HookService {

    fun open(): Channel

    fun Hub.counts(limit: Int, step: Int = 1): Flow<Int>
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

class ServerLog

class ServerChannel : AutoCloseable {

    val listeners = mutableListOf<(Int) -> Unit>()

    override fun close() = Unit
}

@ServerService(
    HookService::class,
    resources = [ResourceBinding(Channel::class, ServerChannel::class)],
    handles = [HandleBinding(Log::class, ServerLog::class)]
)
class HookServerService {

    override fun open(): ServerChannel = ServerChannel()

    override fun log(receiver: ServerChannel): ServerLog = ServerLog()

    override suspend fun entries(receiver: ServerLog, collector: FlowCollector<Int>) {
        listOf(1, 2, 3).forEach { collector.emit(it) }
    }

    override suspend fun counts(
        receiver: Hub,
        limit: Int,
        step: Int,
        collector: FlowCollector<Int>
    ) {
        for (value in 0 until limit step step) {
            collector.emit(value)
        }
    }

    override fun send(receiver: ServerChannel, value: Int) {
        receiver.listeners.toList().forEach { it(value) }
    }

    // The hook is installed while the client collects. The sender never waits, the buffer drops
    // the oldest changes when the client is slow. It first sends 0 once installed.
    override suspend fun updates(receiver: ServerChannel, collector: FlowCollector<Int>) {
        val updates = callbackFlow {
            val listener: (Int) -> Unit = { value -> trySend(value) }

            receiver.listeners += listener
            trySend(0)

            awaitClose { receiver.listeners -= listener }
        }

        updates.buffer(64, BufferOverflow.DROP_OLDEST).collect(collector)
    }
}

@ServerEnvironment(HookServerService::class)
interface HookServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(HookService::class)
class HookClientService

@ClientEnvironment(HookClientService::class)
interface HookClientEnvironment
