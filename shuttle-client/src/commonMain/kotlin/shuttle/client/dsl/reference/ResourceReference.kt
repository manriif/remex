package shuttle.client.dsl.reference

import shuttle.primitive.ResourcePrimitive

// A resource the server keeps, as programs hold it.
public abstract class ResourceReference<T> internal constructor() :
    ReferenceInternal<ResourceReference<T>>,
    ResourcePrimitive<T> {

    final override fun toString(): String = referenceToString()
}
