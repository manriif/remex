package shuttle.server.adapter

import shuttle.annotation.ShuttleGeneratedApi

// Reads the arguments of a service function call. Only they may hold the lambdas a program passes.
// A lambda may be called while its program calls a service function, never after. Its values are
// written like results, its result read like arguments.
@ShuttleGeneratedApi
public interface CallArgumentReader : FunctionArgumentReader {

    // Null when the program passes no lambda, read otherwise.
    public fun <F : Function<*>> readNullableLambda(read: () -> F): F?

    // The lambda the program passes, as the function the generated code makes of its call once.
    // That function, of any arity, passes its values on and returns what the call reads. Every
    // call passing the same lambda gets the same function of the type, named by its classes.
    public fun <F : Function<*>> readLambda(
        type: String,
        function: (call: ServiceLambdaCall) -> F
    ): F

    // A callback of the client the program passes, called back like a lambda, each call a round
    // trip to the client.
    public fun <F : Function<*>> readCallback(
        type: String,
        function: (call: ServiceLambdaCall) -> F
    ): F
}
