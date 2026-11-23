package shuttle.server.session

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import shuttle.internal.ShuttleBinary
import shuttle.internal.hash

// The binaries the clients of a server installed, by the hash the server computed, the least
// recently used dropped first once they weigh more than the capacity. A client sends the hash of
// a program before its binary, so a program the server knows runs without its binary crossing
// again, like after a reload.
internal class ProgramCache(private val capacity: Long) {

    private val binaries = LinkedHashMap<Hash, Cached>()
    private var size = 0L
    private val mutex = Mutex()

    suspend fun get(hash: ByteArray): ShuttleBinary? = mutex.withLock {
        val key = Hash(hash)
        binaries.remove(key)?.also { binaries[key] = it }?.binary
    }

    // A binary heavier than the capacity is not kept.
    suspend fun put(binary: ShuttleBinary) {
        val hash = binary.hash()
        val key = Hash(hash.bytes)

        mutex.withLock {
            binaries.remove(key)?.let { size -= it.size }
            binaries[key] = Cached(binary, hash.size)
            size += hash.size

            val eldest = binaries.values.iterator()

            while (size > capacity) {
                size -= eldest.next().size
                eldest.remove()
            }
        }
    }

    private class Cached(val binary: ShuttleBinary, val size: Long)

    // Compared by its bytes.
    private class Hash(private val bytes: ByteArray) {

        override fun equals(other: Any?): Boolean = other is Hash && bytes.contentEquals(other.bytes)

        override fun hashCode(): Int = bytes.contentHashCode()
    }
}
