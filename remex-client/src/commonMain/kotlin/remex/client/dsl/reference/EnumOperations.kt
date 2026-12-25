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
@file:Suppress("FunctionName", "PropertyName")

package remex.client.dsl.reference

import remex.client.compiler.reference.impl
import remex.client.compiler.reference.ordinal
import remex.client.dsl.enumLiteral
import remex.reference.BooleanReference
import remex.reference.EnumReference
import remex.reference.IntReference

/**
 * The operations of the values of an enum that no composite maps.
 *
 * A program holds such a value as the position of its entry, like Kotlin's `ordinal`.
 */
public interface EnumOperations {

    /**
     * The position of the entry in its enum, like Kotlin's `ordinal`.
     */
    public val <E : Enum<E>> EnumReference<E>.Ordinal: IntReference
        get() = ordinal

    /**
     * Tells whether this value is [entry], like Kotlin's `==`, as in `If(level Is Level.High) { ...
     * }`.
     */
    public infix fun <E : Enum<E>> EnumReference<E>.Is(entry: E): BooleanReference =
        impl.Equals(enumLiteral(entry))
}
