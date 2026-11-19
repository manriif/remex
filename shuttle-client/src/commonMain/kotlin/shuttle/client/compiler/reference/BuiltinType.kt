package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.internal.value.ValueType
import shuttle.reference.BuiltinReference
import shuttle.reference.BooleanReference
import shuttle.reference.ByteReference
import shuttle.reference.ShortReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.FloatReference
import shuttle.reference.DoubleReference
import shuttle.reference.CharReference
import shuttle.reference.StringReference
import shuttle.reference.ByteArrayReference

internal class BuiltinType<T: Any, P : BuiltinReference<P>>(
    val valueType: ValueType.Builtin<T>,
    private val factory: (Operand) -> P
) {

    operator fun invoke(operand: Operand): P = factory(operand)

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