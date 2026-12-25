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
 * Marks a function-type parameter of a service function as a callback that the client
 * implements.
 *
 * The server calls it back while the service function runs, and each call is a round trip to the
 * client.
 *
 * ```kotlin
 * // Asks the client whether to overwrite each note
 * suspend fun restore(path: String, @ClientCallback overwrite: suspend (String) -> Boolean): Int
 * ```
 *
 * A direct call passes a lambda, like `client.restore("notes.zip") { title -> true }`. A program
 * passes the callback that its input holds, a field of a function type.
 *
 * A suspend callback suspends the service function until the client answers. One that is not
 * suspend blocks a thread while it waits. The server then implements the function as [Blocking],
 * in a source set of JVM and native targets only.
 */
@Target(VALUE_PARAMETER)
@Retention(BINARY)
public annotation class ClientCallback
