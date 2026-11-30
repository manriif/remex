package remex.server.adapter

import remex.annotation.RemexGeneratedApi

/**
 * Reads the arguments of a service function call. Only they may hold the lambdas a program passes.
 * A lambda may be called while its program calls a service function, never after. Its values are
 * written like results, its result read like arguments.
 */
@RemexGeneratedApi
public interface CallArgumentReader : FunctionArgumentReader {

    /**
     * Reads a nullable lambda with [read], or gives `null` when the program passes none.
     */
    public fun <F : Function<*>> readNullableLambda(read: () -> F): F?

    /**
     * Reads the lambda that the program passes, as the function that [function] makes of its
     * call, once. That function, of any arity, passes its values on and returns what the call
     * reads. Every call that passes the same lambda gets the same function of the [type], named
     * by its classes.
     */
    public fun <F : Function<*>> readLambda(
        type: String,
        function: (call: ServiceLambdaCall) -> F
    ): F

    /**
     * Reads a callback of the client that the program passes. It is called back like a lambda,
     * and each call is a round trip to the client.
     */
    public fun <F : Function<*>> readCallback(
        type: String,
        function: (call: ServiceLambdaCall) -> F
    ): F

    /**
     * Whether the client sends the input at [index] of the [inputs] that the function declares.
     * An older client may lack the last parameters that have defaults, which then take them.
     */
    public fun knowsInput(index: Int, inputs: Int): Boolean

    override fun absent(): CallArgumentReader
}
