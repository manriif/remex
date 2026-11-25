@file:Suppress("FunctionName", "PropertyName")

package remex.client.dsl.reference

import remex.client.compiler.reference.byteArrayOf
import remex.client.compiler.reference.impl
import remex.reference.ByteArrayReference
import remex.reference.ByteReference
import remex.reference.IntReference

public interface ByteArrayOperations {

    // Like Kotlin's ByteArray(size), filled with zeros.
    public fun ByteArray(size: IntReference): ByteArrayReference = byteArrayOf(size)

    public val ByteArrayReference.Size: IntReference
        get() = impl.Size

    public fun ByteArrayReference.Get(index: IntReference): ByteReference = impl.Get(index)

    public operator fun ByteArrayReference.get(index: IntReference): ByteReference = Get(index)

    public fun ByteArrayReference.Get(index: Int): ByteReference = impl.Get(index)

    public operator fun ByteArrayReference.get(index: Int): ByteReference = Get(index)
}
