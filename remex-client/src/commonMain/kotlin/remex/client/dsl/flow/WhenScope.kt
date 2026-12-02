package remex.client.dsl.flow

import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.ExpressionScope
import remex.reference.BooleanReference

/**
 * The branches of a `When` without a subject, each a condition followed by its body.
 *
 * ```kotlin
 * When {
 *     (stock Equals Literal(0)) { Echo("sold out") }
 *     (stock LessThan Literal(10)) { Echo("running low") }
 * }
 * ```
 *
 * The scope holds expressions only, like Kotlin's `when` between its branches. A condition may
 * call a function, like one of a service, which runs only when the program tests its branch, as in
 * Kotlin.
 *
 * @param R the type that `Return` gives back inside the branches
 * @param T the type of the value of each branch
 */
public interface WhenScope<R, T> : ExpressionScope<R> {

    /**
     * Adds a branch that runs [body] when this condition holds and no branch before it ran.
     */
    @IgnorableReturnValue
    public operator fun BooleanReference.invoke(body: @BlockDsl BlockScope<R>.() -> T)
}
