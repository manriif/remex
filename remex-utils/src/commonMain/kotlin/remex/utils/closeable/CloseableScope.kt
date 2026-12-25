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
package remex.utils.closeable

/**
 * Helper for object implementing [AutoCloseable].
 */
public abstract class CloseableScope : AutoCloseable {

    /**
     * Whether the scope is closed.
     */
    public abstract val closed: Boolean

    /**
     * Notifies about scope closing.
     */
    protected open fun onClose(): Unit = Unit

    /**
     * Throws [IllegalStateException] if [closed] is `true`.
     */
    protected inline fun ensureNotClosed(lazyMessage: () -> String = { "Scope is closed" }) {
        check(!closed, lazyMessage)
    }

    /**
     * Returns [block]'s result or throws [IllegalStateException] if [closed] is `true`.
     */
    @IgnorableReturnValue
    public inline fun <R> notClosed(
        lazyMessage: () -> String = { "Scope is closed" },
        block: () -> R
    ): R {
        check(!closed, lazyMessage)
        return block()
    }
}