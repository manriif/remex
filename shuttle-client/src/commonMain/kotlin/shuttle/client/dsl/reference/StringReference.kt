@file:Suppress("PropertyName")

package shuttle.client.dsl.reference

public abstract class StringReference internal constructor() :
    PrimitiveReferenceInternal<StringReference> {

    public abstract val Length: IntReference
}