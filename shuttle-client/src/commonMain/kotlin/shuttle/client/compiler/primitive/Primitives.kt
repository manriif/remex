package shuttle.client.compiler.primitive

import shuttle.client.compiler.primitive.array.ByteArrayReference
import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.primitive.char.CharReference
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.primitive.number.ByteReference
import shuttle.client.compiler.primitive.number.DoubleReference
import shuttle.client.compiler.primitive.number.FloatReference
import shuttle.client.compiler.primitive.number.IntReference
import shuttle.client.compiler.primitive.number.LongReference
import shuttle.client.compiler.primitive.number.ShortReference
import shuttle.client.compiler.primitive.string.NullableStringReference
import shuttle.client.compiler.primitive.string.StringReference
import shuttle.client.compiler.reference.Reference
import shuttle.value.ValueType
import shuttle.value.ValueType.OfBoolean
import shuttle.value.ValueType.OfByte
import shuttle.value.ValueType.OfByteArray
import shuttle.value.ValueType.OfChar
import shuttle.value.ValueType.OfDouble
import shuttle.value.ValueType.OfFloat
import shuttle.value.ValueType.OfInt
import shuttle.value.ValueType.OfLong
import shuttle.value.ValueType.OfNullableString
import shuttle.value.ValueType.OfShort
import shuttle.value.ValueType.OfString
import kotlin.reflect.KProperty1

internal class PrimitiveMetadata<T, P : Reference.Primitive<T, P>>(
    val type: ValueType<T>,
    val factory: (StackValueSource) -> P
) {

    companion object {

        val boolean = PrimitiveMetadata(OfBoolean, ::BooleanReference)
        val byte = PrimitiveMetadata(OfByte, ::ByteReference)
        val short = PrimitiveMetadata(OfShort, ::ShortReference)
        val int = PrimitiveMetadata(OfInt, ::IntReference)
        val long = PrimitiveMetadata(OfLong, ::LongReference)
        val float = PrimitiveMetadata(OfFloat, ::FloatReference)
        val double = PrimitiveMetadata(OfDouble, ::DoubleReference)
        val char = PrimitiveMetadata(OfChar, ::CharReference)
        val string = PrimitiveMetadata(OfString, ::StringReference)
        val nullableString = PrimitiveMetadata(OfNullableString, ::NullableStringReference)
        val byteArray = PrimitiveMetadata(OfByteArray, ::ByteArrayReference)
    }
}

internal class PrimitiveProperty<Parent, T, P : Reference.Primitive<T, P>>(
    val property: KProperty1<Parent, T>,
    val metadata: PrimitiveMetadata<T, P>
)