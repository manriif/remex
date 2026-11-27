package remex.annotation

/**
 * Marks a model that service functions take, as a parameter or inside another model.
 *
 * The client passes an instance of the class, and the server function receives one. It may hold
 * flows and flow collectors, which live as long as the call, so a function that takes one is
 * suspend. A model that service functions also return is a [FunctionInOut] one.
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class FunctionInput
