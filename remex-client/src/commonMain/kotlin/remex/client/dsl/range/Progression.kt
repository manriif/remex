@file:Suppress("FunctionName")

package remex.client.dsl.range

import remex.annotation.RemexGeneratedApi
import remex.reference.Reference

/**
 * A progression that a `For` runs through, like Kotlin's `IntProgression`, from a bound to another
 * by a step, as in `Literal(10) DownTo Literal(0) Step Literal(2)`.
 *
 * Like a range, hold it with `by` to read its bounds and its step once.
 *
 * @param T the type of the values
 * @param S the type of the step
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface Progression<T, S> : Reference {

    /**
     * Returns a progression of the same bounds that moves by [value] at each step, like Kotlin's
     * `step`.
     *
     * @throws IllegalArgumentException if [value] is not positive
     */
    public infix fun Step(value: S): Progression<T, S>
}
