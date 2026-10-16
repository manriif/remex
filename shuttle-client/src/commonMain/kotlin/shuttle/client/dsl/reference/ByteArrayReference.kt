@file:Suppress("PropertyName")

package shuttle.client.dsl.reference

public abstract class ByteArrayReference internal constructor() :
    PrimitiveReferenceInternal<ByteArrayReference> {

    public abstract val Size: IntReference

    final override fun toString(): String = referenceToString()
}
