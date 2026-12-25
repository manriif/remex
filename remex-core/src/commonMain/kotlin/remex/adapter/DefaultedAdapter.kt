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
import remex.reference.OptionalReference

/**
 * Adapts a nullable value that a program may leave out, from the adapter of its nullable type:
 * a nullable parameter with a default, or such a field of a `@Defaulted` model. It crosses as its
 * presence, then its value, so that one left out differs from one given as `null`.
 *
 * @property adapter the adapter of the value when it is given
 */
@RemexGeneratedApi
public class DefaultedAdapter<T, R>(public val adapter: Adapter<T, R>) :
    Adapter<T, OptionalReference<R>> {

    override fun LeafReader.read(): T {
        val _ = readNullableBoolean()
        return with(adapter) { read() }
    }

    // A direct call gives every argument, so the value is present.
    override fun LeafWriter.write(value: T) {
        writeNullableBoolean(true)
        with(adapter) { write(value) }
    }

    override fun Leaves.absent() {
        absent(1)
        with(adapter) { absent() }
    }
}
