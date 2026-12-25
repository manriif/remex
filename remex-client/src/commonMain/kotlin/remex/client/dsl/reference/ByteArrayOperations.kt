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
@file:Suppress("FunctionName", "PropertyName")

package remex.client.dsl.reference

import remex.client.compiler.reference.byteArrayOf
import remex.client.compiler.reference.impl
import remex.reference.ByteArrayReference
import remex.reference.ByteReference
import remex.reference.IntReference

/**
 * The operations of byte arrays in programs, like the members of Kotlin's `ByteArray`.
 */
public interface ByteArrayOperations {

    /**
     * Creates a byte array of [size] zeros, like Kotlin's `ByteArray(size)`.
     */
    public fun ByteArray(size: IntReference): ByteArrayReference = byteArrayOf(size)

    /**
     * The number of bytes, like Kotlin's `size`.
     */
    public val ByteArrayReference.Size: IntReference
        get() = impl.Size

    /**
     * Returns the byte at [index], like Kotlin's `get`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public fun ByteArrayReference.Get(index: IntReference): ByteReference = impl.Get(index)

    /**
     * Returns the byte at [index], as in `bytes[index]`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public operator fun ByteArrayReference.get(index: IntReference): ByteReference = Get(index)

    /**
     * Returns the byte at [index], like Kotlin's `get`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public fun ByteArrayReference.Get(index: Int): ByteReference = impl.Get(index)

    /**
     * Returns the byte at [index], as in `bytes[0]`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public operator fun ByteArrayReference.get(index: Int): ByteReference = Get(index)
}
