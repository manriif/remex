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
package remex.client.compiler.reference

import remex.reference.PairReference
import remex.reference.TripleReference

// A pair or a triple of program values, like Kotlin's. Its leaves are those of each part in
// order, so a program stores, compares and collects it like a model.

internal class PairReferenceImpl<A, B>(val first: A, val second: B) : PairReference<A, B>

internal class TripleReferenceImpl<A, B, C>(
    val first: A,
    val second: B,
    val third: C
) : TripleReference<A, B, C>

@Suppress("UNCHECKED_CAST")
internal val <A, B> PairReference<A, B>.impl: PairReferenceImpl<A, B>
    get() = resolved<PairReferenceImpl<*, *>>() as PairReferenceImpl<A, B>

@Suppress("UNCHECKED_CAST")
internal val <A, B, C> TripleReference<A, B, C>.impl: TripleReferenceImpl<A, B, C>
    get() = resolved<TripleReferenceImpl<*, *, *>>() as TripleReferenceImpl<A, B, C>
