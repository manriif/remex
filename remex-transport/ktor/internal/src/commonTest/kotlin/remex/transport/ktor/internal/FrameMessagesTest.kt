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
package remex.transport.ktor.internal

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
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

    // A long string reads as it was written, with chars of every size in UTF-8, and a byte
    // order mark first, which is a char like another.
    @Test
    fun longString() {
        val text = "\uFEFF" + "Remex é ✓ 🚀 ".repeat(100)

        assertEquals(text, written { writeString(text) }.readString())
    }

    // UTF-8 cannot carry a lone surrogate, which is replaced as the standard library replaces
    // it on the platform, in a short string and in one long enough for another way of writing.
    @Test
    fun loneSurrogate() {
        val short = "a\uD800b"
        val long = "a".repeat(60) + "\uDC00" + "b".repeat(60)

        val source = written {
            writeString(short)
            writeString(long)
        }

        assertEquals(short.encodeToByteArray().decodeToString(), source.readString())
        assertEquals(long.encodeToByteArray().decodeToString(), source.readString())
    }

    // The size of a string goes before its bytes. One whose bytes need a wider size than its
    // chars would keeps what follows it in place, whichever way its platform writes it.
    @Test
    fun widerSize() {
        val long = "é".repeat(120)
        val short = "中".repeat(50)

        val source = written {
            writeString(long)
            writeString(short)
            writeInt(7)
        }

        assertEquals(long, source.readString())
        assertEquals(short, source.readString())
        assertEquals(7, source.readInt())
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

    // A message ends with how many its sender received, whatever the size of that count, and its
    // values read as they were written. So does one that fills its sink, which is then the frame.
    @Test
    fun message() {
        for (count in listOf(0L, 127L, 128L, 16_384L, Long.MAX_VALUE)) {
            for (capacity in listOf(INITIAL_CAPACITY, 2 + varLongSize(count))) {
                val message = Frames.message(message(count, capacity))

                assertEquals(count, message.received)
                assertEquals(-42, message.source.readInt())
                assertTrue(message.source.exhausted())
            }
        }
    }

    // A message without its count fails, so does a count that never ends.
    @Test
    fun brokenMessage() {
        assertFailsWith<IllegalStateException> { Frames.message(byteArrayOf(Frames.MESSAGE)) }

        assertFailsWith<IllegalStateException> {
            Frames.message(ByteArray(12) { if (it == 0) Frames.MESSAGE else -1 })
        }
    }

    // Messages that leave together read one by one, in order, each with its count. A message
    // alone leaves as it is.
    @Test
    fun batch() {
        val messages = List(3) { message(count = it.toLong()) }
        val counts = mutableListOf<Long>()

        Frames.batch(Frames.framed(messages).data) { message ->
            counts += message.received

            assertEquals(-42, message.source.readInt())
            assertTrue(message.source.exhausted())
        }

        assertEquals(listOf(0L, 1L, 2L), counts)
        assertSame(messages[0], Frames.framed(messages.take(1)).data)
    }

    // A batch fails when a message overruns it, is another frame than a message or lacks its
    // count, and when the batch is over the size that one may have.
    @Test
    fun brokenBatch() {
        fun batch(vararg bytes: Byte) = Frames.batch(byteArrayOf(Frames.BATCH, *bytes)) { }

        assertFailsWith<IllegalStateException> { batch(5, Frames.MESSAGE, 0) }
        assertFailsWith<IllegalStateException> { batch(2, Frames.ACKNOWLEDGMENT, 0) }
        assertFailsWith<IllegalStateException> { batch(1, Frames.MESSAGE) }
        assertFailsWith<IllegalStateException> { batch(0) }
        assertFailsWith<IllegalStateException> { Frames.batch(ByteArray(MAX_BATCH + 1)) { } }
    }

    private fun written(values: FrameSink.() -> Unit): FrameSource =
        FrameSource(FrameSink().apply(values).toByteArray())

    // The frame of a message of one value, whose sender received count messages.
    private fun message(count: Long, capacity: Int = INITIAL_CAPACITY): ByteArray =
        FrameSink(capacity).run {
            writeByte(Frames.MESSAGE)
            writeInt(-42)
            toMessage(count)
        }
}
