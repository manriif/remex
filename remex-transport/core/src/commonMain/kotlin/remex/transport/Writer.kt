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
package remex.transport

/**
 * Writes values in order, for a [Reader] to read them back.
 */
public interface Writer {

    /**
     * Writes a `Boolean`.
     */
    public fun writeBoolean(value: Boolean)

    /**
     * Writes a `Byte`.
     */
    public fun writeByte(value: Byte)

    /**
     * Writes a `Short`.
     */
    public fun writeShort(value: Short)

    /**
     * Writes an `Int`.
     */
    public fun writeInt(value: Int)

    /**
     * Writes a `Long`.
     */
    public fun writeLong(value: Long)

    /**
     * Writes a `Float`.
     */
    public fun writeFloat(value: Float)

    /**
     * Writes a `Double`.
     */
    public fun writeDouble(value: Double)

    /**
     * Writes a `Char`.
     */
    public fun writeChar(value: Char)

    /**
     * Writes a `String`.
     */
    public fun writeString(value: String)

    /**
     * Writes a `ByteArray`.
     */
    public fun writeByteArray(value: ByteArray)
}
