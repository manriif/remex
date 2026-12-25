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
 * Reads values in the order that a [Writer] wrote them. Reading past the last value throws.
 */
public interface Reader {

    /**
     * Reads a `Boolean`.
     */
    public fun readBoolean(): Boolean

    /**
     * Reads a `Byte`.
     */
    public fun readByte(): Byte

    /**
     * Reads a `Short`.
     */
    public fun readShort(): Short

    /**
     * Reads an `Int`.
     */
    public fun readInt(): Int

    /**
     * Reads a `Long`.
     */
    public fun readLong(): Long

    /**
     * Reads a `Float`.
     */
    public fun readFloat(): Float

    /**
     * Reads a `Double`.
     */
    public fun readDouble(): Double

    /**
     * Reads a `Char`.
     */
    public fun readChar(): Char

    /**
     * Reads a `String`.
     */
    public fun readString(): String

    /**
     * Reads a `ByteArray`.
     */
    public fun readByteArray(): ByteArray
}
