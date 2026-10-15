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
import shuttle.client.dsl.reference.PrimitiveReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.value.ValueType

internal class PrimitiveType<T: Any, P : PrimitiveReference<P>>(
    val valueType: ValueType.Primitive<T>,
    private val factory: (Operand) -> P
) {

    operator fun invoke(operand: Operand): P = factory(operand)

    companion object {

        val boolean: PrimitiveType<Boolean, BooleanReference> =
            PrimitiveType(OfBoolean, ::BooleanReferenceImpl)

        val byte: PrimitiveType<Byte, ByteReference> =
            PrimitiveType(OfByte, ::ByteReferenceImpl)

        val short: PrimitiveType<Short, ShortReference> =
            PrimitiveType(OfShort, ::ShortReferenceImpl)

        val int: PrimitiveType<Int, IntReference> =
            PrimitiveType(OfInt, ::IntReferenceImpl)

        val long: PrimitiveType<Long, LongReference> =
            PrimitiveType(OfLong, ::LongReferenceImpl)

        val float: PrimitiveType<Float, FloatReference> =
            PrimitiveType(OfFloat, ::FloatReferenceImpl)

        val double: PrimitiveType<Double, DoubleReference> =
            PrimitiveType(OfDouble, ::DoubleReferenceImpl)

        val char: PrimitiveType<Char, CharReference> =
            PrimitiveType(OfChar, ::CharReferenceImpl)

        val string: PrimitiveType<String, StringReference> =
            PrimitiveType(OfString, ::StringReferenceImpl)

        val byteArray: PrimitiveType<ByteArray, ByteArrayReference> =
            PrimitiveType(OfByteArray, ::ByteArrayReferenceImpl)
    }
}