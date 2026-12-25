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

import remex.annotation.Model
import remex.annotation.RemexGeneratedApi
import remex.reference.CompositeReference

/**
 * Adapts a composite through its mapper and the adapter of its transfer: a builtin adapter or the
 * companion of a [Model].
 *
 * @param M the type of the mapper of the hierarchy of the composite. A subtype goes through a
 * [SubtypeMapper] of it.
 * @property mapper maps a value to its transfer, and back
 * @property transfer the adapter of the transfer
 */
@RemexGeneratedApi
public class CompositeAdapter<T, M : Mapper<*, *>, X, P>(
    public val mapper: Mapper<T, X>,
    public val transfer: Adapter<X, P>
) : Adapter<T, CompositeReference<T, M>> {

    override fun LeafReader.read(): T = mapper.unmap(with(transfer) { read() })

    override fun LeafWriter.write(value: T) {
        with(transfer) { write(mapper.map(value)) }
    }

    override fun Leaves.absent() {
        with(transfer) { absent() }
    }
}
