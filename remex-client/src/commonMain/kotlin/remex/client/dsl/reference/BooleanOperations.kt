@file:Suppress("FunctionName")

package remex.client.dsl.reference

import remex.client.compiler.reference.impl
import remex.reference.BooleanReference

/**
 * The operations of conditions in programs, like the Boolean operators of Kotlin.
 *
 * A condition is a `BooleanReference`, which `If`, `While` and `When` test on the server. `And` and
 * `Or` skip their right side when the left one decides, like Kotlin's `&&` and `||`, so a guard
 * like `(index LessThan list.Size) And (list[index] Equals target)` never reads past the end.
 *
 * ```kotlin
 * If((stock GreaterThan Literal(0)) And !discontinued) {
 *     Echo("available")
 * }
 * ```
 */
public interface BooleanOperations {

    /**
     * Tells whether this condition and [other] both hold, like Kotlin's `&&`. [other] runs only
     * when this condition holds.
     */
    public infix fun BooleanReference.And(other: BooleanReference): BooleanReference =
        impl.And(other)

    /**
     * Tells whether this condition or [other] holds, like Kotlin's `||`. [other] runs only when
     * this condition does not hold.
     */
    public infix fun BooleanReference.Or(other: BooleanReference): BooleanReference = impl.Or(other)

    /**
     * Returns the opposite of this condition, like Kotlin's `!`.
     */
    public fun BooleanReference.Not(): BooleanReference = impl.Not()

    /**
     * Returns the opposite of this condition, as in `!condition`.
     */
    public operator fun BooleanReference.not(): BooleanReference = Not()
}

///////////////////////////////////////////////////////////////////////////
// Condition
///////////////////////////////////////////////////////////////////////////

/**
 * A condition of a program, the `BooleanReference` that `If`, `While` and `When` test.
 */
public typealias Condition = BooleanReference
