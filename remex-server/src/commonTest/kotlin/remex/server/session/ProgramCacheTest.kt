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

import kotlinx.coroutines.test.runTest
import remex.internal.RemexBinary
import remex.internal.bytecode.Bytecode
import remex.internal.hash
import remex.internal.instruction.DropStackInstruction
import remex.internal.session.LayoutTable
import remex.internal.session.ProgramLayouts
import remex.internal.value.Value
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertSame

class ProgramCacheTest {

    // The programs are kept by the hash of their binary, the least recently used dropped first.
    @Test
    fun leastRecentlyUsed() = runTest {
        val one = binary("one")
        val two = binary("two")
        val six = binary("six")
        val cache = ProgramCache(capacity = 2 * one.weight)

        val installedOne = cache.put(one)
        val _ = cache.put(two)
        assertSame(installedOne, cache.get(one.hash().bytes))

        val installedSix = cache.put(six)

        assertNull(cache.get(two.hash().bytes))
        assertSame(installedOne, cache.get(one.hash().bytes))
        assertSame(installedSix, cache.get(six.hash().bytes))
    }

    @Test
    fun heavierThanCapacity() = runTest {
        val binary = binary("heavy")
        val cache = ProgramCache(capacity = binary.weight - 1)

        val _ = cache.put(binary)

        assertNull(cache.get(binary.hash().bytes))
    }

    private val RemexBinary.weight: Long
        get() = hash().size

    private fun binary(constant: String) = RemexBinary(
        code = Bytecode.build { addInstruction(DropStackInstruction) },
        constants = listOf(Value.OfString(constant)),
        locals = emptyList(),
        layouts = ProgramLayouts(
            table = LayoutTable(emptyList()),
            inputs = emptyList(),
            exports = emptyMap(),
            streams = emptyList(),
            collectors = emptyList(),
            callbacks = emptyList()
        )
    )
}
