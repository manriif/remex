package shuttle.client.reference

import shuttle.closeable.UnsafeCloseableScope
import shuttle.codec.BooleanDecoder
import shuttle.codec.ByteArrayDecoder
import shuttle.codec.ByteDecoder
import shuttle.codec.Decoder
import shuttle.codec.DoubleDecoder
import shuttle.codec.Encoder
import shuttle.codec.FloatDecoder
import shuttle.codec.IntDecoder
import shuttle.codec.LongDecoder
import shuttle.codec.NullableStringDecoder
import shuttle.codec.ShortDecoder
import shuttle.codec.StringDecoder
import shuttle.instruction.DataType
import kotlin.reflect.KMutableProperty1
import kotlin.reflect.KProperty1

internal class OutputReferenceMapperScope<O : Any>(
    private val outputReferences: MutableList<OutputReference<O, *>>
): OutputReferenceMapper.Scope<O>,
    UnsafeCloseableScope() {

    private fun <T> createOutputReference(
        property: KMutableProperty1<O, T>,
        encoder: Decoder<T>,
        dataType: DataType
    ): Reference.Output<O, T> {
        val reference = OutputReference(property, encoder, dataType)
        outputReferences.add(reference)
        return reference
    }

    override fun reference(property: KMutableProperty1<O, Boolean>): Reference.Output<O, Boolean> =
        createOutputReference(property, BooleanDecoder, DataType.Boolean)

    override fun reference(property: KMutableProperty1<O, Byte>): Reference.Output<O, Byte> =
        createOutputReference(property, ByteDecoder, DataType.Byte)

    override fun reference(property: KMutableProperty1<O, Short>): Reference.Output<O, Short> =
        createOutputReference(property, ShortDecoder, DataType.Short)

    override fun reference(property: KMutableProperty1<O, Int>): Reference.Output<O, Int> =
        createOutputReference(property, IntDecoder, DataType.Int)

    override fun reference(property: KMutableProperty1<O, Long>): Reference.Output<O, Long> =
        createOutputReference(property, LongDecoder, DataType.Long)

    override fun reference(property: KMutableProperty1<O, Float>): Reference.Output<O, Float> =
        createOutputReference(property, FloatDecoder, DataType.Float)

    override fun reference(property: KMutableProperty1<O, Double>): Reference.Output<O, Double> =
        createOutputReference(property, DoubleDecoder, DataType.Double)

    override fun reference(property: KMutableProperty1<O, ByteArray>): Reference.Output<O, ByteArray> =
        createOutputReference(property, ByteArrayDecoder, DataType.ByteArray)

    override fun reference(property: KMutableProperty1<O, String>): Reference.Output<O, String> =
        createOutputReference(property, StringDecoder, DataType.String)

    override fun reference(property: KMutableProperty1<O, String?>): Reference.Output<O, String?> =
        createOutputReference(property, NullableStringDecoder, DataType.NullableString)

    override fun <T : Any> reference(property: KMutableProperty1<O, T>): Reference.Raw<O, T> =
        RawReference(property)
}