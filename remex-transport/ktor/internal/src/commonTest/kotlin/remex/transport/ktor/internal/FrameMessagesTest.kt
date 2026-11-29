package remex.transport.ktor.internal

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class FrameMessagesTest {

    // Every value reads as it was written.
    @Test
    fun values() {
        val source = written {
            writeBoolean(true)
            writeBoolean(false)
            writeByte(Byte.MIN_VALUE)
            writeShort(Short.MAX_VALUE)
            writeInt(-42)
            writeInt(Int.MIN_VALUE)
            writeInt(Int.MAX_VALUE)
            writeLong(Long.MIN_VALUE)
            writeLong(Long.MAX_VALUE)
            writeFloat(Float.NaN)
            writeDouble(Double.MAX_VALUE)
            writeChar('￿')
            writeString("")
            writeString("Remex ✓ 🚀")
            writeByteArray(byteArrayOf(-1, 0, 127))
            writeByteArray(byteArrayOf())
        }

        assertEquals(true, source.readBoolean())
        assertEquals(false, source.readBoolean())
        assertEquals(Byte.MIN_VALUE, source.readByte())
        assertEquals(Short.MAX_VALUE, source.readShort())
        assertEquals(-42, source.readInt())
        assertEquals(Int.MIN_VALUE, source.readInt())
        assertEquals(Int.MAX_VALUE, source.readInt())
        assertEquals(Long.MIN_VALUE, source.readLong())
        assertEquals(Long.MAX_VALUE, source.readLong())
        assertTrue(source.readFloat().isNaN())
        assertEquals(Double.MAX_VALUE, source.readDouble())
        assertEquals('￿', source.readChar())
        assertEquals("", source.readString())
        assertEquals("Remex ✓ 🚀", source.readString())
        assertContentEquals(byteArrayOf(-1, 0, 127), source.readByteArray())
        assertContentEquals(byteArrayOf(), source.readByteArray())
        assertTrue(source.exhausted())
    }

    // UTF-8 cannot carry a lone surrogate, which becomes a question mark on every platform.
    @Test
    fun loneSurrogate() {
        val source = written { writeString("a\uD800b") }

        assertEquals("a?b", source.readString())
    }

    // A size beyond the bytes left fails before anything is allocated.
    @Test
    fun overrun() {
        assertFailsWith<IllegalStateException> { written { writeInt(100) }.readByteArray() }
        assertFailsWith<IllegalStateException> { written { writeInt(-1) }.readString() }
    }

    // Reading past the end fails, so does a boolean of another byte, or a value written late.
    @Test
    fun misuse() {
        assertFails { written { writeByte(Byte.MIN_VALUE) }.readInt() }
        assertFailsWith<IllegalStateException> { written { writeByte(2) }.readBoolean() }
        assertFailsWith<IllegalStateException> { written { repeat(5) { writeByte(-1) } }.readInt() }

        val sink = FrameSink()
        sink.close()

        assertFailsWith<IllegalStateException> { sink.writeInt(1) }
    }

    private fun written(values: FrameSink.() -> Unit): FrameSource =
        FrameSource(FrameSink().apply(values).toByteArray())
}
