package remex.client.dsl.literal

import remex.annotation.RemexGeneratedApi
import remex.reference.OptionalReference
import remex.reference.SealedReference

/**
 * The type of `Null`, the `null` of a program, which fits any nullable value, a sealed one too,
 * like Kotlin's `null`. The compiler lays it out like the type of its place, every leaf null. Where
 * the place has no type of its own, the branches of an `If` and the elements of a collection give
 * it their shape.
 *
 * A `var` of a nullable type starts from `Null`, as in
 * `var count: OptionalReference<IntReference> by Null`, or from a typed `null` when its type is
 * left out, as in `var count by Null(Int)`. The compiler reports a `var` by `Null` of a type that
 * no adapter builds, like an optional throwable.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface NullLiterals : OptionalReference<Nothing>, SealedReference<Nothing?>
