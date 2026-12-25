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
package remex.client.stream

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.annotation.RemexGeneratedApi
import remex.utils.flow.uncheckedFlow

/**
 * A cold flow that runs [call] once per collection, emitting into its collector. The generated
 * direct calls of a function that returns a flow use it.
 *
 * A failure downstream, like a `take` that stops the collection, cancels the run on the server.
 */
@RemexGeneratedApi
public fun <T> invocationFlow(call: suspend (FlowCollector<T>) -> Unit): Flow<T> =
    uncheckedFlow { call(DownstreamCollector(it)) }
