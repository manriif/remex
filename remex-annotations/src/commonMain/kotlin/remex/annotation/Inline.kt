package remex.annotation

/**
 * Marks a function of a service body that the client service writes with the program DSL, out of
 * other functions. It is never sent to the server.
 *
 * ```kotlin
 * @Service(id = "app.Notes")
 * interface NotesService {
 *
 *     fun search(query: String): List<Note>
 *
 *     @Inline
 *     fun countOf(query: String): Int
 * }
 *
 * @ClientService(NotesService::class)
 * class NotesClientService {
 *
 *     context(provider: Provider)
 *     override fun <R> BlockScope<R>.countOf(query: StringReference): IntReference =
 *         Search(query).Size
 * }
 * ```
 *
 * A program calls it like any function of the service, as in `CountOf(query)`, and gets its body
 * in place of the call. Its parameters, then its trailing lambdas, become those of the function
 * that programs call, each as a reference. Its type parameter stands for any reference.
 *
 * @property member the name of the function that the client service implements, when it differs
 * from the declared one. It tells apart overloads that differ only by their type arguments, like
 * `sum` on `Iterable<Byte>` and on `Iterable<Int>`, which Kotlin/Wasm would mix up.
 */
@Target(FUNCTION)
@Retention(BINARY)
public annotation class Inline(val member: String = "")
