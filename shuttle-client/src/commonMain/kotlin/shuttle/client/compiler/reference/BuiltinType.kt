package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.value.ValueType

internal class BuiltinType<T: Any, P : BuiltinReference<P>>(
    val valueType: ValueType.Builtin<T>,
    private val factory: (Operand) -> P
) {

    operator fun invoke(operand: Operand): P = factory(operand)

    companion object {

        val boolean: BuiltinType<Boolean, BooleanReference> =
            BuiltinType(OfBoolean, ::BooleanReferenceImpl)

        val byte: BuiltinType<Byte, ByteReference> =
            BuiltinType(OfByte, ::ByteReferenceImpl)

        val short: BuiltinType<Short, ShortReference> =
            BuiltinType(OfShort, ::ShortReferenceImpl)

        val int: BuiltinType<Int, IntReference> =
            BuiltinType(OfInt, ::IntReferenceImpl)

        val long: BuiltinType<Long, LongReference> =
            BuiltinType(OfLong, ::LongReferenceImpl)

        val float: BuiltinType<Float, FloatReference> =
            BuiltinType(OfFloat, ::FloatReferenceImpl)

        val double: BuiltinType<Double, DoubleReference> =
            BuiltinType(OfDouble, ::DoubleReferenceImpl)

        val char: BuiltinType<Char, CharReference> =
            BuiltinType(OfChar, ::CharReferenceImpl)

        val string: BuiltinType<String, StringReference> =
            BuiltinType(OfString, ::StringReferenceImpl)

        val byteArray: BuiltinType<ByteArray, ByteArrayReference> =
            BuiltinType(OfByteArray, ::ByteArrayReferenceImpl)
    }
}