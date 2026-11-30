package remex.server.adapter

import remex.annotation.RemexGeneratedApi

/**
 * Calls a lambda that a program passes to a service function. Its values are written like
 * results, and its result is read like arguments.
 */
@RemexGeneratedApi
public interface ServiceLambdaCall {

    /**
     * Calls a lambda that does not suspend, since its caller does not.
     */
    public fun <R> call(
        values: (results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R
    ): R

    /**
     * Calls a suspend lambda, which runs on the thread of its program whatever the context that
     * calls it.
     */
    public suspend fun <R> callSuspend(
        values: (results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R
    ): R
}
