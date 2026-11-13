package shuttle.server.adapter

import shuttle.annotation.ShuttleGeneratedApi

// Reads the arguments of a service function call. Only they may hold the lambdas a program passes.
// A lambda may be called while its program calls a service function, never after. Its values are
// written like results, its result read like arguments.
@ShuttleGeneratedApi
public interface CallArgumentReader : FunctionArgumentReader {

    // Null when the program passes no lambda, read otherwise.
    public fun <F : Function<*>> readNullableLambda(read: () -> F): F?

    // The lambda the program passes. Its generated function type, of any arity, passes its values
    // on and returns what the call reads.
    public fun readLambda(): ServiceLambdaCall
}
