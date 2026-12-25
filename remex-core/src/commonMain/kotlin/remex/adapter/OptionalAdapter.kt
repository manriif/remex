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
 * Adapts a nullable value, from the adapter of what it holds. A value that takes the null in its
 * own leaf, like a builtin, crosses as that leaf, any other behind its presence.
 *
 * @property adapter the adapter of the value when it is present
 */
@RemexGeneratedApi
public class OptionalAdapter<T, I>(public val adapter: Adapter<T, I>) :
    Adapter<T?, OptionalReference<I>> {

    override fun LeafReader.read(): T? = with(adapter) { readNullable() }

    override fun LeafWriter.write(value: T?) {
        with(adapter) { writeNullable(value) }
    }

    // The nullable form of a nullable value is itself.
    override fun LeafReader.readNullable(): T? = read()

    override fun LeafWriter.writeNullable(value: T?) {
        write(value)
    }

    override fun Leaves.absent() {
        with(adapter) { absentNullable() }
    }

    override fun Leaves.absentNullable() {
        absent()
    }

    override fun equals(other: Any?): Boolean =
        other is OptionalAdapter<*, *> && other.adapter == adapter

    override fun hashCode(): Int = 31 * adapter.hashCode() + 8
}
