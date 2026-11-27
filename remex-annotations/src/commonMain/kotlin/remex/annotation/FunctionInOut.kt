package remex.annotation

/**
 * Marks a model that service functions both take and return, as a [FunctionInput] and a
 * [FunctionOutput] model at once. It cannot hold flows nor flow collectors.
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class FunctionInOut
