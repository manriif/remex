@file:Suppress("FunctionName")

package remex.client.dsl.flow

import remex.annotation.RemexGeneratedApi
import remex.client.dsl.BlockScope
import remex.client.dsl.reference.Condition

/**
 * The scope of the body of a `Do`, which ends with [While].
 *
 * @param R the type that `Return` gives back inside the body
 */
public interface DoWhileScope<R> : BlockScope<R> {

    /**
     * Ends the body of a `Do` with the [condition] that runs the body again while it holds.
     *
     * The body ends with it, unless the body always leaves the loop, like with `Break()`. The
     * server tests [condition] after each turn, and runs the functions it calls each time, after a
     * `Continue()` too.
     */
    public fun While(condition: Condition): DoWhileCondition

    /**
     * Ends the body of a `Do` like `While`, with the [condition] that runs after each turn.
     *
     * The compiler plugin passes the condition of every `While` this way, so the functions it calls
     * run at each test, after a `Continue()` too.
     */
    @RemexGeneratedApi
    public fun While(condition: BlockScope<R>.() -> Condition): DoWhileCondition
}
