@file:Suppress("FunctionName")

package remex.client.dsl.flow

import remex.annotation.RemexGeneratedApi
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.reference.Condition

/**
 * An `If` that takes more branches with [ElseIf], then its `Else`.
 *
 * [BlockScope.If] creates it. Chain its branches on it in a single statement, since an `If` kept in
 * a Kotlin variable takes no branch after the next statement.
 *
 * @param R the type that `Return` gives back inside the branches
 * @param T the type of the value of each branch
 */
public interface If<R, T> : Conditional<R, T> {

    /**
     * Adds a branch that runs [body] when [condition] holds and no branch before it ran, like
     * Kotlin's `else if`. [condition] runs only when no branch before it ran, so the functions it
     * calls do too.
     *
     * ```kotlin
     * If(score GreaterThan Literal(90)) {
     *     Echo("excellent")
     * }.ElseIf(score GreaterThan Literal(50)) {
     *     Echo("passed")
     * }
     * ```
     */
    @IgnorableReturnValue
    public fun ElseIf(
        condition: Condition,
        body: @BlockDsl BlockScope<R>.() -> T
    ): If<R, T>

    /**
     * Adds a branch like `ElseIf`, whose [condition] runs only when no branch before it ran.
     *
     * The compiler plugin passes the condition of every `ElseIf` this way, so the functions it
     * calls run only where Kotlin's `else if` would run them.
     */
    @RemexGeneratedApi
    @IgnorableReturnValue
    public fun ElseIf(
        condition: BlockScope<R>.() -> Condition,
        body: @BlockDsl BlockScope<R>.() -> T
    ): If<R, T>
}
