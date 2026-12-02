@file:Suppress("FunctionName")

package remex.client.dsl.range

import remex.annotation.RemexGeneratedApi
import remex.reference.BooleanReference
import remex.reference.Reference

/**
 * A range of values, like Kotlin's `ClosedRange` or `OpenEndRange`, made with `..` or `RangeUntil`,
 * as in `Literal(1)..limit`.
 *
 * Hold it with `by` to read its bounds once, as in `val window by Literal(0)..last`. With `=`, the
 * bounds are read again at each use. A `When` branch takes Kotlin ranges only, so test this one
 * with a condition, like `(range Contains value) { ... }`.
 *
 * @param T the type of the values
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface Range<T> : Reference {

    /**
     * Tells whether the range holds [other], like Kotlin's `in`, as in `range Contains value`.
     */
    public infix fun Contains(other: T): BooleanReference
}
