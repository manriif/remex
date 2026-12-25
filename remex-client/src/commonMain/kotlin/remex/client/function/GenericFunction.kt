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

/**
 * A service function with type parameters, registered once like any other. Each call gets the
 * invocable for the adapters of its type arguments. The generated API calls it.
 *
 * A value of a type parameter crosses like a value of its type argument. The server never knows
 * that type, so the call sends the shape of each argument first.
 */
@RemexGeneratedApi
public interface GenericFunction {

    /**
     * Returns the invocable of the function for the adapters of its type arguments, in the order
     * of its type parameters, and those of its input and output. A function that takes or gives
     * nothing has the `UnitAdapter` there.
     */
    public fun <Input, Import : Any, Export : Any, Output> invocable(
        typeArguments: List<Adapter<*, *>>,
        input: Adapter<Input, Import>,
        output: Adapter<Output, Export>
    ): Invocable<Input, Import, Export, Output>
}
