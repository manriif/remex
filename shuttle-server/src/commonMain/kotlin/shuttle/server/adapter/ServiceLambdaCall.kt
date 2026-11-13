package shuttle.server.adapter

import shuttle.annotation.ShuttleGeneratedApi

// A lambda a program passes to a service function. Its values are written like results, its
// result read like arguments.
@ShuttleGeneratedApi
public interface ServiceLambdaCall {

    // The lambda must not suspend, since its caller does not.
    public fun <R> call(
        values: (results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R
    ): R

    // A suspend lambda runs on the thread of its program, whatever the context calling it.
    public suspend fun <R> callSuspend(
        values: (results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R
    ): R
}
