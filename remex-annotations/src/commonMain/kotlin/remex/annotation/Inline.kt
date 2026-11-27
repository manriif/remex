package remex.annotation

/**
 * Marks a function of a service body that the client service writes with the program DSL. It is
 * never sent to the server.
 *
 * Its parameters, then its trailing lambdas, become those of the function that programs call.
 * Its type parameter stands for any reference.
 *
 * @property member the name of the function that the client service implements, when it differs
 * from the declared one. It tells apart overloads that differ only by their type arguments, like
 * `sum` on `Iterable<Byte>` and on `Iterable<Int>`, which Kotlin/Wasm would mix up.
 */
@Target(FUNCTION)
@Retention(BINARY)
public annotation class Inline(val member: String = "")
