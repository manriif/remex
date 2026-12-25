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
package remex.client.function

import remex.adapter.Adapter
import remex.annotation.RemexGeneratedApi
import remex.client.invocable.Invocable
import remex.client.invocable.InvocableFunction
import remex.client.invocable.InvocableImpl.Companion.impl
import remex.client.invocable.InvocableProgram

/**
 * Returns the invocable of the same service function for the direct call of a resource that
 * inherits the function. The function is a member of a handle marker that the marker of the
 * resource extends. A handle never leaves the server, so the resource crosses in its place,
 * through [input]. The generated API calls it.
 */
@RemexGeneratedApi
public fun <Input, Import, Export : Any, Output> Invocable<*, *, Export, Output>.inherited(
    input: Adapter<Input, Import>
): Invocable<Input, Import, Export, Output> = when (val function = impl) {
    is InvocableFunction -> function.inherited(input)
    is InvocableProgram<*, *, *, *, *> -> error("A resource only inherits a service function")
}
