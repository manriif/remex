@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

import shuttle.primitive.ByteArrayPrimitive

public abstract class ByteArrayReference internal constructor() :
    BuiltinReferenceInternal<ByteArrayReference>,
    ByteArrayPrimitive {

    public abstract val Size: IntReference

    public abstract fun Get(index: IntReference): ByteReference

    public operator fun get(index: IntReference): ByteReference = Get(index)

    public abstract fun Get(index: Int): ByteReference

    public operator fun get(index: Int): ByteReference = Get(index)

    public abstract fun IsEmpty(): BooleanReference

    public abstract fun IsNotEmpty(): BooleanReference

    final override fun toString(): String = referenceToString()
}
