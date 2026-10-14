@file:Suppress("PropertyName")

package shuttle.client.dsl.reference

public abstract class StringReference internal constructor() :
    PrimitiveReferenceInternal<String, StringReference> {

    public abstract val Length: IntReference
}