package remex.annotation

/**
 * Marks a function of the program DSL whose result is an expression, like a property. A program
 * computes such a result again at each use when a `val` holds it with `=`, and once when it holds
 * it with `by`. The compiler plugin warns when the expression reads something that changes.
 */
@RemexGeneratedApi
@Target(FUNCTION)
@Retention(BINARY)
public annotation class Reevaluated
