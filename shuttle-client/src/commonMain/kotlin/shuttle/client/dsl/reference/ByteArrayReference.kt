@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

import shuttle.primitive.ByteArrayPrimitive

public abstract class ByteArrayReference internal constructor() :
    BuiltinReferenceInternal<ByteArrayReference>,
    ByteArrayPrimitive {

    public abstract val Size: IntReference

    public abstract fun IsEmpty(): BooleanReference

    public abstract fun IsNotEmpty(): BooleanReference

    final override fun toString(): String = referenceToString()
}
