package shuttle.tests.closing

import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.ResourceBinding
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// A buffer refusing to close while a statement uses it, like a Ksqlite buffer.
interface Buffer {

    fun size(): Int
}

@Service(id = "test.ClosingService", resources = [Buffer::class])
interface ClosingService {

    fun buffer(): Buffer

    // The statements no longer use the buffers.
    fun unbind()
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

class BoundBuffer : AutoCloseable {

    var bound = true
    var closed = false

    override fun close() {
        check(!bound) { "The buffer is in use" }
        closed = true
    }
}

@ServerService(
    ClosingService::class,
    resources = [ResourceBinding(Buffer::class, BoundBuffer::class)]
)
class ClosingServerService {

    val buffers = mutableListOf<BoundBuffer>()

    override fun buffer(): BoundBuffer = BoundBuffer().also(buffers::add)

    override fun size(receiver: BoundBuffer): Int = 0

    override fun unbind() {
        buffers.forEach { it.bound = false }
    }
}

@ServerEnvironment(ClosingServerService::class)
interface ClosingServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(ClosingService::class)
class ClosingClientService

@ClientEnvironment(ClosingClientService::class)
interface ClosingClientEnvironment
