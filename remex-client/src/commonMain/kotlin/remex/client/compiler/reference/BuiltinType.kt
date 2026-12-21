package remex.client.compiler.reference

import remex.client.compiler.block.Operand
import remex.client.compiler.literal.LiteralOperand
import remex.internal.value.ValueType
import remex.reference.BuiltinReference
import remex.reference.BooleanReference
import remex.reference.ByteReference
import remex.reference.ShortReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.FloatReference
import remex.reference.DoubleReference
import remex.reference.CharReference
import remex.reference.StringReference
import remex.reference.ByteArrayReference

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