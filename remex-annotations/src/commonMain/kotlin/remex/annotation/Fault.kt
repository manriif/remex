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
 * Marks a class as a fault: the data of an error that crosses from a server to its clients. A
 * service lists its faults in [Service.faults].
 *
 * A fault extends another fault, up to the builtin `remex.stdlib.Throwable`, as a Kotlin
 * exception extends `Throwable`. The faults of the common Kotlin exceptions are in the package
 * `remex.stdlib`.
 *
 * ```kotlin
 * import remex.stdlib.NoSuchElementException
 *
 * @Fault
 * class NoteNotFound(val id: Long) : NoSuchElementException("No note $id")
 * ```
 *
 * A fault is not a Kotlin exception. The compiler plugin gives the service a `Faults` interface
 * with two functions per fault, which its client and server services implement. One recognizes
 * the fault in a Kotlin exception, the other builds the exception back:
 *
 * ```kotlin
 * override fun noteNotFound(throwable: Throwable): NoteNotFound? =
 *     (throwable as? NoteNotFoundException)?.let { NoteNotFound(it.id) }
 *
 * override fun noteNotFound(model: NoteNotFound, cause: Throwable?): NoteNotFoundException =
 *     NoteNotFoundException(model.id)
 * ```
 *
 * A program catches a fault by its name, like `Catch(NoteNotFound) { ... }`, and the parents of
 * a fault catch it too.
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class Fault
