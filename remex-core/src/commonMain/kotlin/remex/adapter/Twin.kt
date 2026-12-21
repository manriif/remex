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
     * What describes this twin: the companion of its model, or the adapter of a generic one. A
     * function, so that it never clashes with a field.
     */
    @RemexGeneratedApi
    public fun descriptor(): TwinDescriptor<Self>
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
