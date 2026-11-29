package remex.adapter

import remex.annotation.RemexGeneratedApi
import remex.reference.OptionalReference
import remex.reference.SealedReference

/**
 * The twin of a model, which lays itself out in fields. Remex generates both.
 *
 * A twin is its own optional, like a builtin, so it fills a nullable field as it is.
 *
 * @param Self the type of the twin
 */
public interface Twin<Self : Twin<Self>> : OptionalReference<Self> {

    /**
     * Gives the name of the model, then each field in order, and builds a twin of what [scope]
     * returns.
     */
    @RemexGeneratedApi
    public fun layout(scope: TwinScope): Self
}

/**
 * The twin of a case of a sealed hierarchy, a concrete class or an object.
 *
 * It is a value of every sealed class above it. Programs hold it as a value of the case until it
 * fills a sealed field.
 *
 * @param Self the type of the twin
 * @param M the type of the case
 */
public interface SealedTwin<Self : SealedTwin<Self, M>, out M> : Twin<Self>, SealedReference<M> {

    /**
     * The type of the case: the companion of its class, or its object. A function, so that it
     * never clashes with a field.
     */
    @RemexGeneratedApi
    public fun caseType(): SealedCaseType<M, Self>
}

/**
 * Receives the layout of a twin. See [Twin.layout].
 */
@RemexGeneratedApi
public interface TwinScope {

    /**
     * Gives the name of the model.
     */
    public fun model(name: String)

    /**
     * Gives a field, and returns the value that the new twin holds.
     */
    public fun <T> field(name: String, value: T): T

    /**
     * Gives a nullable field, with the adapter of what it holds: the companion of a model, a
     * composite adapter or a nullable builtin adapter. Null, which has no shape, takes the shape
     * that this adapter gives.
     */
    public fun <T> optionalField(name: String, value: T, adapter: Any): T

    /**
     * Gives a field of a sealed class, nullable or not, which is one leaf whatever case it holds.
     */
    public fun <T> sealedField(name: String, value: T): T
}
