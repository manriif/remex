package shuttle.client.dsl.reference

import shuttle.primitive.OptionalPrimitive
import shuttle.primitive.ResourcePrimitive

// A resource the server keeps, as programs hold it.
// It is its own optional, like a builtin, so it fills a nullable field as it is.
public abstract class ResourceReference<T> internal constructor() :
    ReferenceInternal<ResourceReference<T>>,
    ResourcePrimitive<T>,
    OptionalPrimitive<ResourceReference<T>> {

    final override fun toString(): String = referenceToString()
}
