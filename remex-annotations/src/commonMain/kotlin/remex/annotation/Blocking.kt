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
 * Marks a server service, or one of its functions, whose functions block the calling thread,
 * like a file read.
 *
 * Remex runs such a function on the blocking dispatcher of the server, so that its program keeps
 * running meanwhile. The annotation of a function wins over the one of its service. A suspend
 * function, or one that returns a flow, chooses its own context as in Kotlin, so it is never
 * blocking.
 *
 * ```kotlin
 * // Every function of the class blocks
 * @ServerService(NotesService::class)
 * @Blocking
 * class NotesServerService(private val store: NoteStore) {
 *
 *     override fun search(query: String): List<Note> = store.search(query)
 *
 *     // Interrupts the thread when its program is cancelled
 *     @Blocking(interruptible = true)
 *     override fun delete(id: Long) {
 *         store.delete(id)
 *     }
 * }
 * ```
 *
 * Cancelling the program waits until the blocking call returns, like Kotlin's `withContext`.
 *
 * @property interruptible whether cancelling the program interrupts the thread of the call, like
 * Kotlin's `runInterruptible`. Only the JVM and Android can interrupt a thread.
 */
@Target(CLASS, FUNCTION)
@Retention(BINARY)
public annotation class Blocking(val interruptible: Boolean = false)
