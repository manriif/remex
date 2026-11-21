package shuttle.server.session

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import shuttle.internal.ShuttleBinary
import shuttle.internal.hash

// The binaries the clients of a server installed, by the hash the server computed, the least
// recently used dropped first. A client sends the hash of a program before its binary, so a
// program the server knows runs without its binary crossing again, like after a reload.
internal class ProgramCache(private val capacity: Int) {

    private val binaries = LinkedHashMap<Hash, ShuttleBinary>()
    private val mutex = Mutex()

    suspend fun get(hash: ByteArray): ShuttleBinary? = mutex.withLock {
        val key = Hash(hash)
        binaries.remove(key)?.also { binaries[key] = it }
    }

    suspend fun put(binary: ShuttleBinary) {
        val key = Hash(binary.hash())

        mutex.withLock {
            binaries.remove(key)
            binaries[key] = binary

            if (binaries.size > capacity) {
                binaries.remove(binaries.keys.first())
            }
        }
    }

    // Compared by its bytes.
    private class Hash(private val bytes: ByteArray) {

        override fun equals(other: Any?): Boolean = other is Hash && bytes.contentEquals(other.bytes)

        override fun hashCode(): Int = bytes.contentHashCode()
    }
}
