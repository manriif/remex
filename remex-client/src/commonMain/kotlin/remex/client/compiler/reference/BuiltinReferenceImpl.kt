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

import remex.client.compiler.block.Operand
import remex.internal.value.ValueType
import remex.reference.BooleanReference
import remex.reference.BuiltinReference
import remex.reference.OptionalReference
import remex.reference.StringReference

/**
 * A non-null builtin, an optional of itself whose check is its value.
 */
internal class BuiltinReferenceImpl<P : BuiltinReference<P>>(
    override val type: BuiltinType<*, P>,
    override val operand: Operand
) : BuiltinReferenceInternal<P> {

    override val valueType: ValueType<*>
        get() = type.valueType

    private val optional: OptionalReferenceImpl<P>
        get() = OptionalReferenceImpl.of(type, operand)

    override fun withOperand(operand: Operand): P = type(operand)

    override fun ToString(): StringReference = optional.ToString()

    override fun Equals(other: OptionalReference<P>): BooleanReference = optional.Equals(other)

    override fun NotEquals(other: OptionalReference<P>): BooleanReference =
        optional.NotEquals(other)

    override fun IsNull(): BooleanReference = optional.IsNull()

    override fun IsNotNull(): BooleanReference = optional.IsNotNull()

    override fun OrElse(fallback: P): P = type(operand)

    override fun OrElse(fallback: OptionalReference<P>): OptionalReference<P> = optional

    override fun OrThrow(): P = type(operand)
}
