package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.PrimitiveReference
import shuttle.value.ValueType

internal class PrimitiveType<T, P : PrimitiveReference<T, P>>(
    val valueType: ValueType.Primitive<T>,
    private val factory: (Operand) -> P
) {

    operator fun invoke(operand: Operand): P = factory(operand)

    companion object {

        val boolean = PrimitiveType(OfBoolean, ::BooleanReferenceImpl)
        val byte = PrimitiveType(OfByte, ::ByteReferenceImpl)
        val short = PrimitiveType(OfShort, ::ShortReferenceImpl)
        val int = PrimitiveType(OfInt, ::IntReferenceImpl)
        val long = PrimitiveType(OfLong, ::LongReferenceImpl)
        val float = PrimitiveType(OfFloat, ::FloatReferenceImpl)
        val double = PrimitiveType(OfDouble, ::DoubleReferenceImpl)
        val char = PrimitiveType(OfChar, ::CharReferenceImpl)
        val string = PrimitiveType(OfString, ::StringReferenceImpl)
        val byteArray = PrimitiveType(OfByteArray, ::ByteArrayReferenceImpl)
    }
}