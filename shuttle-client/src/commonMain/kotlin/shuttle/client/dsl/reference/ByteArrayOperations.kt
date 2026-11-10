@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

import shuttle.reference.ListReference
import shuttle.client.compiler.reference.bytes
import shuttle.client.compiler.reference.impl
import shuttle.reference.BooleanReference
import shuttle.reference.ByteArrayReference
import shuttle.reference.ByteReference
import shuttle.reference.IntReference

public interface ByteArrayOperations {

    public val ByteArrayReference.Size: IntReference
        get() = impl.Size

    public fun ByteArrayReference.Get(index: IntReference): ByteReference = impl.Get(index)

    public operator fun ByteArrayReference.get(index: IntReference): ByteReference = Get(index)

    public fun ByteArrayReference.Get(index: Int): ByteReference = impl.Get(index)

    public operator fun ByteArrayReference.get(index: Int): ByteReference = Get(index)

    public fun ByteArrayReference.IsEmpty(): BooleanReference = impl.IsEmpty()

    public fun ByteArrayReference.IsNotEmpty(): BooleanReference = impl.IsNotEmpty()

    public fun ByteArrayReference.ToList(): ListReference<ByteReference> = bytes()
}
