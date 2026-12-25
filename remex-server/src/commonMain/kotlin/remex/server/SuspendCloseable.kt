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
package remex.server

/**
 * A resource whose close suspends, like one over a storage that answers later. A class that the
 * server keeps for a resource marker implements it where it cannot close without suspending, in
 * place of [AutoCloseable].
 *
 * ```kotlin
 * class StoredFile(private val file: AsyncFile) : SuspendCloseable {
 *
 *     override suspend fun close() {
 *         // Remex waits until the last bytes are stored
 *         file.flush()
 *         file.release()
 *     }
 * }
 *
 * @ServerService(
 *     FilesService::class,
 *     resources = [ResourceBinding(File::class, StoredFile::class)]
 * )
 * class FilesServerService
 * ```
 *
 * Remex calls [close] where it closes an [AutoCloseable] resource: when the client or a program
 * closes it, when the program that created it ends without returning it, and when its session
 * ends. The call is never cancelled, so a close that started always runs to its end. A close that
 * never returns then holds the end of its session.
 */
public interface SuspendCloseable {

    /**
     * Closes the resource, and suspends until it is closed.
     *
     * Remex calls it again later when it throws, so a second call must do no harm.
     */
    public suspend fun close()
}
