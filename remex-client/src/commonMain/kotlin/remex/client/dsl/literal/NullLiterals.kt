package remex.client.dsl.literal

import remex.annotation.RemexGeneratedApi
import remex.reference.OptionalReference
import remex.reference.SealedReference

/**
 * The type of `Null`, the `null` of a program, which fits any nullable value, a sealed one too,
 * like Kotlin's `null`. A variable, the branches of an `If` and the elements of a collection give
 * it their shape.
 *
 * A `var` declared with a nullable type starts from a typed `null`, like `var count by Null(Int)`,
 * since only that gives the shape of the values it takes later. The compiler reports such a `var`
 * declared `by Null`.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface NullLiterals : OptionalReference<Nothing>, SealedReference<Nothing?>
