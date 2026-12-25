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
package remex.adapter

import remex.annotation.RemexGeneratedApi

/**
 * Calls a lambda that a program passes to a service function. Its values are written like
 * results, and its result is read like arguments.
 */
@RemexGeneratedApi
public interface LambdaCall {

    /**
     * Calls a lambda that does not suspend, since its caller does not.
     */
    public fun <R> call(
        values: (results: LeafWriter) -> Unit,
        result: (arguments: LeafReader) -> R
    ): R

    /**
     * Calls a suspend lambda, which runs on the thread of its program whatever the context that
     * calls it.
     */
    public suspend fun <R> callSuspend(
        values: (results: LeafWriter) -> Unit,
        result: (arguments: LeafReader) -> R
    ): R
}
