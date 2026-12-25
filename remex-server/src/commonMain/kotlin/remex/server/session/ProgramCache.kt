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
package remex.server.session

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import remex.internal.RemexBinary
import remex.internal.hash
import remex.server.interpreter.InstalledProgram

/**
 * The programs the clients of a server installed, decoded once, by the hash the server computed of
 * their binary. The least recently used are dropped first once their binaries weigh more than the
 * capacity. A client sends the hash of a program before its binary, so a program the server knows
 * runs without its binary crossing again, like after a reload. A server that holds none would miss
 * every hash, so it asks the clients that connect meanwhile for the binaries at once.
 */
internal class ProgramCache(private val capacity: Long) {

    private val programs = LinkedHashMap<Hash, Cached>()
    private var size = 0L
    private val mutex = Mutex()

    suspend fun isEmpty(): Boolean = mutex.withLock { programs.isEmpty() }

    suspend fun get(hash: ByteArray): InstalledProgram? = mutex.withLock {
        val key = Hash(hash)
        programs.remove(key)?.also { programs[key] = it }?.program
    }

    /**
     * A binary heavier than the capacity is not kept.
     */
    suspend fun put(binary: RemexBinary): InstalledProgram {
        val hash = binary.hash()
        val key = Hash(hash.bytes)
        val program = InstalledProgram(binary)

        mutex.withLock {
            programs.remove(key)?.let { size -= it.size }
            programs[key] = Cached(program, hash.size)
            size += hash.size

            val eldest = programs.values.iterator()

            while (size > capacity) {
                size -= eldest.next().size
                eldest.remove()
            }
        }

        return program
    }

    private class Cached(val program: InstalledProgram, val size: Long)

    // Compared by its bytes.
    private class Hash(private val bytes: ByteArray) {

        override fun equals(other: Any?): Boolean =
            other is Hash && bytes.contentEquals(other.bytes)

        override fun hashCode(): Int = bytes.contentHashCode()
    }
}
