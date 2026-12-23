// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.ClientService
import remex.annotation.Model
import remex.annotation.Service
import remex.handle.ServerHandle

interface Buffer

// A case holding a handle makes the whole sealed output one, so only programs call serialize.
@Model
sealed interface Serialized {

    @Model
    class Copied(val bytes: ByteArray) : Serialized

    @Model
    class Borrowed(val buffer: ServerHandle<Buffer>) : Serialized
}

@Service(id = "test.SerializeService", handles = [Buffer::class])
interface SerializeService {

    fun serialize(): Serialized

    fun size(): Long
}

@ClientService(SerializeService::class)
class SerializeClientService
