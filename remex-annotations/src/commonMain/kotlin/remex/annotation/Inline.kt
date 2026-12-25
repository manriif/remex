/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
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
