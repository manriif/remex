@file:Suppress("FunctionName")

package remex.client.dsl.flow

import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.Expression

/**
 * An `If` or a `When` that can still take its `Else`.
 *
 * Without an `Else`, the flow is a statement and gives no value. [Else] adds the last branch and
 * gives the value of the whole. Only a `When` whose subject has known values gives its value
 * without one, as [ExhaustiveWhen] tells.
 *
 * @param R the type that `Return` gives back inside the branches
 * @param T the type of the value of each branch
 */
public interface Conditional<R, T> {

    /**
     * Adds the branch that runs when no other one does, like Kotlin's `else`, and returns the value
     * of the whole.
     *
     * The value is the one of the branch that ran. Hold it with `by`, or ignore it to use the flow
     * as a statement.
     *
     * ```kotlin
     * val label by If(count Equals Literal(0)) {
     *     Literal("empty")
     * }.Else {
     *     Literal("filled")
     * }
     * ```
     *
     * A flow takes one `Else`, as its last branch, which a chain of calls enforces. A flow kept in
     * a Kotlin variable that takes a second `Else`, or a branch after it, fails when the client
     * builds the program.
     */
    @IgnorableReturnValue
    public fun Else(body: @BlockDsl BlockScope<R>.() -> T): Expression<T>
}
