package shuttle.server.session

import shuttle.codec.Encoder
import shuttle.codec.encode
import shuttle.server.adapter.ResultWriter
import shuttle.value.ValueType

// Writes leaves into a message with the codecs of their value types, as the client decodes them.
internal class EncoderResultWriter(private val scope: Encoder.Scope) : ResultWriter {

    override fun writeBoolean(value: Boolean) = ValueType.OfBoolean.encode(scope, value)

    override fun writeByte(value: Byte) = ValueType.OfByte.encode(scope, value)

    override fun writeShort(value: Short) = ValueType.OfShort.encode(scope, value)

    override fun writeInt(value: Int) = ValueType.OfInt.encode(scope, value)

    override fun writeLong(value: Long) = ValueType.OfLong.encode(scope, value)

    override fun writeFloat(value: Float) = ValueType.OfFloat.encode(scope, value)

    override fun writeDouble(value: Double) = ValueType.OfDouble.encode(scope, value)

    override fun writeChar(value: Char) = ValueType.OfChar.encode(scope, value)

    override fun writeString(value: String) = ValueType.OfString.encode(scope, value)

    override fun writeByteArray(value: ByteArray) = ValueType.OfByteArray.encode(scope, value)

    override fun writeNullableBoolean(value: Boolean?) = write(ValueType.OfBoolean, value)

    override fun writeNullableByte(value: Byte?) = write(ValueType.OfByte, value)

    override fun writeNullableShort(value: Short?) = write(ValueType.OfShort, value)

    override fun writeNullableInt(value: Int?) = write(ValueType.OfInt, value)

    override fun writeNullableLong(value: Long?) = write(ValueType.OfLong, value)

    override fun writeNullableFloat(value: Float?) = write(ValueType.OfFloat, value)

    override fun writeNullableDouble(value: Double?) = write(ValueType.OfDouble, value)

    override fun writeNullableChar(value: Char?) = write(ValueType.OfChar, value)

    override fun writeNullableString(value: String?) = write(ValueType.OfString, value)

    override fun writeNullableByteArray(value: ByteArray?) = write(ValueType.OfByteArray, value)

    private fun <T : Any> write(type: ValueType.Builtin<T>, value: T?) =
        ValueType.nullable(type).encode(scope, value)
}
