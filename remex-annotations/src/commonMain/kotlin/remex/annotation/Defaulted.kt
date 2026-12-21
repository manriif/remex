package remex.annotation

/**
 * Marks a [Model] whose fields with a default value may be left out by a program that builds it,
 * like the defaulted parameters of a function. The server then computes the default.
 *
 * ```kotlin
 * @Model
 * @Defaulted
 * class Filter(val text: String, val limit: Int = 20)
 * ```
 *
 * In a program, a field that has a default is an optional reference, since it may be left out.
 * `Null` leaves it out, and `Optional(value)` sets it:
 *
 * ```kotlin
 * // The server reads a limit of 20
 * Latest(Filter(text, Null))
 *
 * Latest(Filter(text, Optional(Literal(5))))
 * ```
 *
 * A direct call builds the class as usual, like `client.latest(Filter("kotlin"))`.
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class Defaulted
