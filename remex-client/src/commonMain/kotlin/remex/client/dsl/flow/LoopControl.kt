@file:Suppress("FunctionName")

package remex.client.dsl.flow

/**
 * The control of a loop, which its body gets, like Kotlin's `break` and `continue`.
 *
 * Each loop gives its own, so an inner loop can leave the outer one through the control of the
 * outer loop, like a labeled `break` in Kotlin.
 *
 * ```kotlin
 * For(rows) { outer, row ->
 *     For(row) { _, cell ->
 *         If(cell Equals Literal(0)) { outer.Break() }
 *     }
 * }
 * ```
 *
 * A task that the body starts, like an `Async`, cannot use it, which the compiler plugin reports
 * as `LOOP_CONTROL_IN_TASK`.
 */
public interface LoopControl {

    /**
     * Leaves the loop at once, like Kotlin's `break`. The program goes on after the loop.
     */
    public fun Break(): Nothing

    /**
     * Ends the current turn at once, like Kotlin's `continue`. The loop goes on with its next
     * element, or tests its condition.
     */
    public fun Continue(): Nothing
}
