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
import remex.client.compiler.literal.LiteralOperand
import remex.internal.value.ValueType
import remex.reference.BooleanReference
import remex.reference.BuiltinReference
import remex.reference.ByteArrayReference
import remex.reference.ByteReference
import remex.reference.CharReference
import remex.reference.DoubleReference
import remex.reference.FloatReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.ShortReference
import remex.reference.StringReference

internal class BuiltinType<T: Any, P : BuiltinReference<P>>(
    val valueType: ValueType.Builtin<T>,
    private val factory: (Operand) -> P
) {

    operator fun invoke(operand: Operand): P = factory(operand)

    /**
     * The literal of a Kotlin value of this type, like `Literal(1)` for an Int.
     */
    fun literal(value: T): P = invoke(LiteralOperand(valueType.toValue(value)))

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        val Boolean: BuiltinType<Boolean, BooleanReference> =
            BuiltinType(OfBoolean, ::BooleanReferenceImpl)

        val Byte: BuiltinType<Byte, ByteReference> =
            BuiltinType(OfByte, ::ByteReferenceImpl)

        val Short: BuiltinType<Short, ShortReference> =
            BuiltinType(OfShort, ::ShortReferenceImpl)

        val Int: BuiltinType<Int, IntReference> =
            BuiltinType(OfInt, ::IntReferenceImpl)

        val Long: BuiltinType<Long, LongReference> =
            BuiltinType(OfLong, ::LongReferenceImpl)

        val Float: BuiltinType<Float, FloatReference> =
            BuiltinType(OfFloat, ::FloatReferenceImpl)

        val Double: BuiltinType<Double, DoubleReference> =
            BuiltinType(OfDouble, ::DoubleReferenceImpl)

        val Char: BuiltinType<Char, CharReference> =
            BuiltinType(OfChar, ::CharReferenceImpl)

        val String: BuiltinType<String, StringReference> =
            BuiltinType(OfString, ::StringReferenceImpl)

        val ByteArray: BuiltinType<ByteArray, ByteArrayReference> =
            BuiltinType(OfByteArray, ::ByteArrayReferenceImpl)
    }
}