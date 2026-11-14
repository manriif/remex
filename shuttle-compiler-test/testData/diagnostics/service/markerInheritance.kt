// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.HandleBinding
import shuttle.annotation.ServerService
import shuttle.annotation.Service

interface Readable {

    fun read(): Int
}

interface Buffer : Readable

@Service(id = "test.BufferService", handles = [Readable::class, Buffer::class])
interface BufferService

open class ServerReadable

class ServerBuffer : ServerReadable()

class Unrelated

// A handle of a marker is one of every marker it extends, so their bound types follow.
@ServerService(
    BufferService::class,
    handles = [
        HandleBinding(Readable::class, ServerReadable::class),
        HandleBinding(Buffer::class, ServerBuffer::class)
    ]
)
class BufferServerService {

    override fun read(receiver: ServerReadable): Int = 1
}

@ServerService(
    BufferService::class,
    handles = [
        HandleBinding(Readable::class, ServerReadable::class),
        <!BINDING_INHERITANCE!>HandleBinding(Buffer::class, Unrelated::class)<!>
    ]
)
class UnrelatedServerService {

    override fun read(receiver: ServerReadable): Int = 1
}
