package shuttle.server.adapter

import shuttle.annotation.ShuttleGeneratedApi

// Reads the arguments of a service function call. Only they may hold the lambdas a program passes.
// A lambda may be called while its program calls a service function, never after. Its values are
// written like results, its result read like arguments.
@ShuttleGeneratedApi
public interface CallArgumentReader : FunctionArgumentReader {

    // Null when the program passes no lambda, read otherwise.
    public fun <F : Function<*>> readNullableLambda(read: () -> F): F?

    // The lambda must not suspend, since its caller does not.
    public fun <R> readLambda(result: (arguments: FunctionArgumentReader) -> R): () -> R

    public fun <A, R> readLambda(
        a: (value: A, results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R
    ): (A) -> R

    public fun <A, B, R> readLambda(
        a: (value: A, results: FunctionResultWriter) -> Unit,
        b: (value: B, results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R
    ): (A, B) -> R

    public fun <A, B, C, R> readLambda(
        a: (value: A, results: FunctionResultWriter) -> Unit,
        b: (value: B, results: FunctionResultWriter) -> Unit,
        c: (value: C, results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R
    ): (A, B, C) -> R

    // A suspend lambda runs on the thread of its program, whatever the context calling it.
    public fun <R> readSuspendLambda(
        result: (arguments: FunctionArgumentReader) -> R
    ): suspend () -> R

    public fun <A, R> readSuspendLambda(
        a: (value: A, results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R
    ): suspend (A) -> R

    public fun <A, B, R> readSuspendLambda(
        a: (value: A, results: FunctionResultWriter) -> Unit,
        b: (value: B, results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R
    ): suspend (A, B) -> R

    public fun <A, B, C, R> readSuspendLambda(
        a: (value: A, results: FunctionResultWriter) -> Unit,
        b: (value: B, results: FunctionResultWriter) -> Unit,
        c: (value: C, results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R
    ): suspend (A, B, C) -> R
}
