package remex.annotation

/**
 * Marks a model that service functions return, directly or inside another model.
 *
 * It cannot hold flows nor flow collectors. A model that service functions also take is a
 * [FunctionInOut] one.
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class FunctionOutput
