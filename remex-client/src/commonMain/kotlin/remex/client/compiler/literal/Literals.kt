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

package remex.client.compiler.literal

import remex.adapter.Adapter
import remex.adapter.CompositeAdapter
import remex.adapter.Mapper
import remex.adapter.Twin
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.CompositeReferenceImpl
import remex.client.compiler.reference.OptionalReferenceImpl
import remex.client.compiler.reference.ReferenceBuilder
import remex.client.compiler.reference.absentOf
import remex.client.compiler.reference.operand.LiteralSource
import remex.client.dsl.literal.LiteralScope
import remex.client.field.leaves
import remex.internal.value.Value
import remex.reference.BooleanReference
import remex.reference.ByteArrayReference
import remex.reference.ByteReference
import remex.reference.CharReference
import remex.reference.CompositeReference
import remex.reference.DoubleReference
import remex.reference.FloatReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.OptionalReference
import remex.reference.ShortReference
import remex.reference.StringReference

/**
 * The literals of a program, which the defaults of [LiteralScope] and the compiler create.
 */
internal object Literals {

    ///////////////////////////////////////////////////////////////////////////
    // Null
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("UNCHECKED_CAST")
    fun <M : Twin<M>> Null(adapter: Adapter<*, M>): OptionalReference<M> =
        absentOf(adapter) as OptionalReference<M>

    ///////////////////////////////////////////////////////////////////////////
    // Builtin
    ///////////////////////////////////////////////////////////////////////////

    fun Literal(value: Boolean): BooleanReference =
        BuiltinType.Boolean(LiteralOperand(Value.OfBoolean(value)))

    fun Literal(value: Byte): ByteReference =
        BuiltinType.Byte(LiteralOperand(Value.OfByte(value)))

    fun Literal(value: Short): ShortReference =
        BuiltinType.Short(LiteralOperand(Value.OfShort(value)))

    fun Literal(value: Int): IntReference =
        BuiltinType.Int(LiteralOperand(Value.OfInt(value)))

    fun Literal(value: Long): LongReference =
        BuiltinType.Long(LiteralOperand(Value.OfLong(value)))

    fun Literal(value: Float): FloatReference =
        BuiltinType.Float(LiteralOperand(Value.OfFloat(value)))

    fun Literal(value: Double): DoubleReference =
        BuiltinType.Double(LiteralOperand(Value.OfDouble(value)))

    fun Literal(value: Char): CharReference =
        BuiltinType.Char(LiteralOperand(Value.OfChar(value)))

    fun Literal(value: String): StringReference =
        BuiltinType.String(LiteralOperand(Value.OfString(value)))

    fun Literal(value: ByteArray): ByteArrayReference =
        BuiltinType.ByteArray(LiteralOperand(Value.OfByteArray(value.copyOf())))

    ///////////////////////////////////////////////////////////////////////////
    // Optional builtin
    ///////////////////////////////////////////////////////////////////////////

    fun Literal(value: Boolean?): OptionalReference<BooleanReference> =
        if (value == null) NullLiteralsImpl.of(BuiltinType.Boolean) else Literal(value)

    fun Literal(value: Byte?): OptionalReference<ByteReference> =
        if (value == null) NullLiteralsImpl.of(BuiltinType.Byte) else Literal(value)

    fun Literal(value: Short?): OptionalReference<ShortReference> =
        if (value == null) NullLiteralsImpl.of(BuiltinType.Short) else Literal(value)

    fun Literal(value: Int?): OptionalReference<IntReference> =
        if (value == null) NullLiteralsImpl.of(BuiltinType.Int) else Literal(value)

    fun Literal(value: Long?): OptionalReference<LongReference> =
        if (value == null) NullLiteralsImpl.of(BuiltinType.Long) else Literal(value)

    fun Literal(value: Float?): OptionalReference<FloatReference> =
        if (value == null) NullLiteralsImpl.of(BuiltinType.Float) else Literal(value)

    fun Literal(value: Double?): OptionalReference<DoubleReference> =
        if (value == null) NullLiteralsImpl.of(BuiltinType.Double) else Literal(value)

    fun Literal(value: Char?): OptionalReference<CharReference> =
        if (value == null) NullLiteralsImpl.of(BuiltinType.Char) else Literal(value)

    fun Literal(value: String?): OptionalReference<StringReference> =
        if (value == null) NullLiteralsImpl.of(BuiltinType.String) else Literal(value)

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    // The mapped value is imported as constants, like an input would be.
    fun <T, M : Mapper<*, *>, X, P> CompositeLiteral(
        value: T,
        mapper: Mapper<T, X>,
        transfer: Adapter<X, P>
    ): CompositeReference<T, M> {
        val leaves = transfer.leaves(mapper.map(value))
        val inner = ReferenceBuilder(LiteralSource(leaves.iterator())).build<P>(transfer)

        return CompositeReferenceImpl(inner, mapper)
    }

    fun <T, M : Mapper<*, *>, X, P> OptionalCompositeLiteral(
        value: T?,
        mapper: Mapper<T, X>,
        transfer: Adapter<X, P>
    ): OptionalReference<CompositeReference<T, M>> {
        if (value != null) {
            return OptionalReferenceImpl.present(CompositeLiteral(value, mapper, transfer))
        }

        val absent = absentOf(CompositeAdapter<T, M, X, P>(mapper, transfer))

        @Suppress("UNCHECKED_CAST")
        return absent as OptionalReference<CompositeReference<T, M>>
    }
}
