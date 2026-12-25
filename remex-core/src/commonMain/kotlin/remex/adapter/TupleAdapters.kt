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
import remex.reference.PairReference
import remex.reference.TripleReference

/**
 * Adapts a `Pair`, from the adapters of its parts. Remex uses it like the companion of a model.
 *
 * @property first the adapter of the first part
 * @property second the adapter of the second part
 */
@RemexGeneratedApi
public class PairAdapter<A, AI, B, BI>(
    public val first: Adapter<A, AI>,
    public val second: Adapter<B, BI>
) : Adapter<Pair<A, B>, PairReference<AI, BI>> {

    override fun LeafReader.read(): Pair<A, B> =
        Pair(with(first) { read() }, with(second) { read() })

    override fun LeafWriter.write(value: Pair<A, B>) {
        with(first) { write(value.first) }
        with(second) { write(value.second) }
    }

    override fun Leaves.absent() {
        with(first) { absent() }
        with(second) { absent() }
    }

    override fun equals(other: Any?): Boolean =
        other is PairAdapter<*, *, *, *> && other.first == first && other.second == second

    override fun hashCode(): Int = 31 * (31 * first.hashCode() + second.hashCode()) + 4
}

/**
 * Adapts a `Triple`, from the adapters of its parts. Remex uses it like the companion of a model.
 *
 * @property first the adapter of the first part
 * @property second the adapter of the second part
 * @property third the adapter of the third part
 */
@RemexGeneratedApi
public class TripleAdapter<A, AI, B, BI, C, CI>(
    public val first: Adapter<A, AI>,
    public val second: Adapter<B, BI>,
    public val third: Adapter<C, CI>
) : Adapter<Triple<A, B, C>, TripleReference<AI, BI, CI>> {

    override fun LeafReader.read(): Triple<A, B, C> =
        Triple(with(first) { read() }, with(second) { read() }, with(third) { read() })

    override fun LeafWriter.write(value: Triple<A, B, C>) {
        with(first) { write(value.first) }
        with(second) { write(value.second) }
        with(third) { write(value.third) }
    }

    override fun Leaves.absent() {
        with(first) { absent() }
        with(second) { absent() }
        with(third) { absent() }
    }

    override fun equals(other: Any?): Boolean = other is TripleAdapter<*, *, *, *, *, *> &&
            other.first == first && other.second == second && other.third == third

    override fun hashCode(): Int =
        31 * (31 * (31 * first.hashCode() + second.hashCode()) + third.hashCode()) + 5
}
