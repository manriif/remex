// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.ClientService
import shuttle.annotation.FunctionOutput
import shuttle.annotation.Service
import shuttle.handle.ServerHandle

interface Buffer

// A case holding a handle makes the whole sealed output one, so only programs call serialize.
@FunctionOutput
sealed interface Serialized {

    @FunctionOutput
    class Copied(val bytes: ByteArray) : Serialized

    @FunctionOutput
    class Borrowed(val buffer: ServerHandle<Buffer>) : Serialized
}

@Service(id = "test.SerializeService", handles = [Buffer::class])
interface SerializeService {

    fun serialize(): Serialized

    fun size(): Long
}

@ClientService(SerializeService::class)
class SerializeClientService
