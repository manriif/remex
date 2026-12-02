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
