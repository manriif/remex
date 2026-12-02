package remex.client.dsl

/**
 * Marks the scopes of the program DSL, so that a nested block cannot use the scope of an outer one
 * by mistake.
 *
 * A labeled `this` that reaches an outer scope anyway is reported by the compiler plugin as
 * `OUTER_SCOPE`.
 */
@DslMarker
@Target(CLASS, PROPERTY, FIELD, TYPE, FUNCTION)
public annotation class BlockDsl