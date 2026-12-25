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
@file:Suppress("FunctionName")

package remex.client.compiler.reference.capability

import remex.client.compiler.reference.resolved
import remex.reference.BooleanReference
import remex.reference.DoubleReference
import remex.reference.FloatReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.NumberReference

internal interface Numeric<N : NumberReference<N>> {

    fun Inc(): N

    fun Dec(): N

    fun UnaryPlus(): N

    fun UnaryMinus(): N

    fun ToInt(): IntReference

    fun ToLong(): LongReference

    fun ToFloat(): FloatReference

    fun ToDouble(): DoubleReference

    infix fun LessThan(other: NumberReference<*>): BooleanReference

    infix fun LessThanOrEqual(other: NumberReference<*>): BooleanReference

    infix fun GreaterThan(other: NumberReference<*>): BooleanReference

    infix fun GreaterThanOrEqual(other: NumberReference<*>): BooleanReference
}

@Suppress("UNCHECKED_CAST")
internal val <N : NumberReference<N>> N.numeric: Numeric<N>
    get() = resolved<Numeric<*>>() as Numeric<N>
