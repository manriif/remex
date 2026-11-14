@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.byteArrayOf
import shuttle.client.compiler.reference.impl
import shuttle.reference.ByteArrayReference
import shuttle.reference.ByteReference
import shuttle.reference.IntReference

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
