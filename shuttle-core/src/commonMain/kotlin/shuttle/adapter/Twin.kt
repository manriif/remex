package shuttle.adapter

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.primitive.OptionalPrimitive

// The twin of a model, which lays itself out in fields. Shuttle generates both.
// A twin is its own optional, like a builtin, so it fills a nullable field as it is.
public interface Twin<Self : Twin<Self>> : OptionalPrimitive<Self> {

    // Gives the model name, then each field in order, and builds a twin of what the scope returns.
    @ShuttleGeneratedApi
    public fun layout(scope: TwinScope): Self
}

@ShuttleGeneratedApi
public interface TwinScope {

    public fun model(name: String)

    public fun <T> field(name: String, value: T): T

    // A nullable field, with the adapter of what it holds: the companion of a model, a composite
    // adapter or a nullable builtin adapter. Null, which has no shape, takes the shape it gives.
    public fun <T> optionalField(name: String, value: T, adapter: Any): T
}
