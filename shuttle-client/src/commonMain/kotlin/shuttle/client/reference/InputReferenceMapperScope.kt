package shuttle.client.reference

import shuttle.closeable.UnsafeCloseableScope
import shuttle.codec.BooleanEncoder
import shuttle.codec.ByteArrayEncoder
import shuttle.codec.ByteEncoder
import shuttle.codec.DoubleEncoder
import shuttle.codec.Encoder
import shuttle.codec.FloatEncoder
import shuttle.codec.IntEncoder
import shuttle.codec.LongEncoder
import shuttle.codec.NullableStringEncoder
import shuttle.codec.ShortEncoder
import shuttle.codec.StringEncoder
import shuttle.instruction.DataType
import kotlin.reflect.KProperty1

internal class InputReferenceMapperScope<I>(
    private val inputReferences: MutableList<InputReference<I, *>>
) : InputReferenceMapper.Scope<I>,
    UnsafeCloseableScope() {

    private fun <T> createInputReference(
        property: KProperty1<I, T>,
        encoder: Encoder<T>,
        dataType: DataType
    ): Reference.Input<I, T> {
        val reference = InputReference(property, encoder, dataType)
        inputReferences.add(reference)
        return reference
    }

    override fun reference(property: KProperty1<I, Boolean>): Reference.Input<I, Boolean> =
        createInputReference(property, BooleanEncoder, DataType.Boolean)

    override fun reference(property: KProperty1<I, Byte>): Reference.Input<I, Byte> =
        createInputReference(property, ByteEncoder, DataType.Byte)

    override fun reference(property: KProperty1<I, Short>): Reference.Input<I, Short> =
        createInputReference(property, ShortEncoder, DataType.Short)

    override fun reference(property: KProperty1<I, Int>): Reference.Input<I, Int> =
        createInputReference(property, IntEncoder, DataType.Int)

    override fun reference(property: KProperty1<I, Long>): Reference.Input<I, Long> =
        createInputReference(property, LongEncoder, DataType.Long)

    override fun reference(property: KProperty1<I, Float>): Reference.Input<I, Float> =
        createInputReference(property, FloatEncoder, DataType.Float)

    override fun reference(property: KProperty1<I, Double>): Reference.Input<I, Double> =
        createInputReference(property, DoubleEncoder, DataType.Double)

    override fun reference(property: KProperty1<I, ByteArray>): Reference.Input<I, ByteArray> =
        createInputReference(property, ByteArrayEncoder, DataType.ByteArray)

    override fun reference(property: KProperty1<I, String>): Reference.Input<I, String> =
        createInputReference(property, StringEncoder, DataType.String)

    override fun reference(property: KProperty1<I, String?>): Reference.Input<I, String?> =
        createInputReference(property, NullableStringEncoder, DataType.NullableString)

    override fun <T : Any> reference(property: KProperty1<I, T>): Reference<T> =
        FunctionInputReference(property)
}