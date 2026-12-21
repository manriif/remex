package remex.adapter

import remex.annotation.RemexGeneratedApi

/**
 * Calls a lambda that a program passes to a service function. Its values are written like
 * results, and its result is read like arguments.
 */
@RemexGeneratedApi
public interface LambdaCall {

    /**
     * Calls a lambda that does not suspend, since its caller does not.
     */
    public fun <R> call(
        values: (results: LeafWriter) -> Unit,
        result: (arguments: LeafReader) -> R
    ): R

    /**
     * Calls a suspend lambda, which runs on the thread of its program whatever the context that
     * calls it.
     */
    public suspend fun <R> callSuspend(
        values: (results: LeafWriter) -> Unit,
        result: (arguments: LeafReader) -> R
    ): R
}
