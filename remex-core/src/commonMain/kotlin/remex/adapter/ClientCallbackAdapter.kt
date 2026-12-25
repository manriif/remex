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
import remex.reference.ClientCallbackReference

/**
 * Tells how the client answers the server that calls one of its callbacks back.
 *
 * It also adapts the callback to the input that holds it, as one leaf, so a nullable callback
 * sits behind its presence like a nullable model.
 *
 * @property values the adapters that read the values of a call, like the elements of a collector
 * @property result the adapter that writes the result, like the elements of a flow, or `null` for
 * `Unit`
 * @property call calls the callback with the values read
 */
@RemexGeneratedApi
public class ClientCallbackAdapter<F : Function<*>>(
    public val values: List<Adapter<*, *>>,
    public val result: Adapter<*, *>?,
    public val call: suspend (callback: F, values: List<Any?>) -> Any?
) : LeafAdapter<F, ClientCallbackReference<F>> {

    // The service function that takes a callback reads it, since only its code knows its type.
    override fun LeafReader.read(): F = error("A callback is read by the function that takes it")

    // Each call reads its values in order, then writes what the callback returns.
    @Suppress("UNCHECKED_CAST")
    override fun LeafWriter.write(value: F) {
        writeCallback(value) { function, arguments, returned ->
            val given = values.map { with(it) { arguments.read() } }
            val result = call(function, given)

            (this@ClientCallbackAdapter.result as Adapter<Any?, *>?)?.run {
                returned.write(result)
            }
        }
    }

    override fun Leaves.absent() {
        absentCallback()
    }
}
