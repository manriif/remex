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
package remex.client.invocable

import kotlin.jvm.JvmInline

/**
 * The state of a [Call], which goes from [Queued] to [Running], then to [Executed] or [Failed].
 *
 * @param T the type of the output of the call
 */
public sealed interface CallState<out T> {

    /**
     * The call waits to be sent to the server.
     */
    public data object Queued : CallState<Nothing>

    /**
     * The call reached the server, which runs it.
     */
    public data object Running : CallState<Nothing>

    /**
     * The call ended, with its output or its failure.
     */
    public sealed interface Completed<out T> : CallState<T>

    /**
     * The call gave its output, [value].
     */
    @JvmInline
    public value class Executed<T>(public val value: T) : Completed<T>

    /**
     * The call failed with [cause], like a fault of a service, or a `CancellationException` when
     * it was cancelled.
     */
    @JvmInline
    public value class Failed(public val cause: Throwable) : Completed<Nothing>
}
