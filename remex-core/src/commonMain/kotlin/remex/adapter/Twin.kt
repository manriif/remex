package remex.adapter

import remex.annotation.RemexGeneratedApi
import remex.reference.OptionalReference
import remex.reference.SealedReference

// The twin of a model, which lays itself out in fields. Remex generates both.
// A twin is its own optional, like a builtin, so it fills a nullable field as it is.
public interface Twin<Self : Twin<Self>> : OptionalReference<Self> {

    // Gives the model name, then each field in order, and builds a twin of what the scope returns.
    @RemexGeneratedApi
    public fun layout(scope: TwinScope): Self
}

// The twin of a case of a sealed hierarchy, a concrete class or an object. It is a value of every
// sealed class above it, held by programs as a value of the case until it fills a sealed field.
public interface SealedTwin<Self : SealedTwin<Self, M>, out M> : Twin<Self>, SealedReference<M> {

    // The type of the case: the companion of its class, or its object. A function, so it never
    // clashes with a field.
    @RemexGeneratedApi
    public fun caseType(): SealedCaseType<M, Self>
}

@RemexGeneratedApi
public interface TwinScope {

    public fun model(name: String)

    public fun <T> field(name: String, value: T): T

    // A nullable field, with the adapter of what it holds: the companion of a model, a composite
    // adapter or a nullable builtin adapter. Null, which has no shape, takes the shape it gives.
    public fun <T> optionalField(name: String, value: T, adapter: Any): T

    // A field of a sealed class, nullable or not, one leaf whatever case it holds.
    public fun <T> sealedField(name: String, value: T): T
}
