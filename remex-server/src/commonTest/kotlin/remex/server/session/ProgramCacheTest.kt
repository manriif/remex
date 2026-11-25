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
