package shuttle.client.reference

import shuttle.closeable.UnsafeCloseableScope
import shuttle.codec.BooleanDecoder
import shuttle.codec.ByteArrayDecoder
import shuttle.codec.ByteDecoder
import shuttle.codec.Decoder
import shuttle.codec.DoubleDecoder
import shuttle.codec.FloatDecoder
import shuttle.codec.IntDecoder
import shuttle.codec.LongDecoder
import shuttle.codec.NullableStringDecoder
import shuttle.codec.ShortDecoder
import shuttle.codec.StringDecoder
import shuttle.instruction.DataType
import kotlin.reflect.KMutableProperty1

internal open class ExportMapperScope<O>(
    private val outputReferences: MutableList<ExportReference<O, *>>
) : ExportMapper.Scope.Extended<O>,
    UnsafeCloseableScope() {

    private fun <T> createExportReference(
        property: KMutableProperty1<O, T>,
        encoder: Decoder<T>,
        dataType: DataType
    ): Reference.Export<O, T> {
        val reference = ExportReference(property, encoder, dataType)
        outputReferences.add(reference)
        return reference
    }

    override fun reference(property: KMutableProperty1<O, Boolean>): Reference.Export<O, Boolean> =
        createExportReference(property, BooleanDecoder, DataType.Boolean)

    override fun reference(property: KMutableProperty1<O, Byte>): Reference.Export<O, Byte> =
        createExportReference(property, ByteDecoder, DataType.Byte)

    override fun reference(property: KMutableProperty1<O, Short>): Reference.Export<O, Short> =
        createExportReference(property, ShortDecoder, DataType.Short)

    override fun reference(property: KMutableProperty1<O, Int>): Reference.Export<O, Int> =
        createExportReference(property, IntDecoder, DataType.Int)

    override fun reference(property: KMutableProperty1<O, Long>): Reference.Export<O, Long> =
        createExportReference(property, LongDecoder, DataType.Long)

    override fun reference(property: KMutableProperty1<O, Float>): Reference.Export<O, Float> =
        createExportReference(property, FloatDecoder, DataType.Float)

    override fun reference(property: KMutableProperty1<O, Double>): Reference.Export<O, Double> =
        createExportReference(property, DoubleDecoder, DataType.Double)

    override fun reference(property: KMutableProperty1<O, ByteArray>): Reference.Export<O, ByteArray> =
        createExportReference(property, ByteArrayDecoder, DataType.ByteArray)

    override fun reference(property: KMutableProperty1<O, String>): Reference.Export<O, String> =
        createExportReference(property, StringDecoder, DataType.String)

    override fun reference(property: KMutableProperty1<O, String?>): Reference.Export<O, String?> =
        createExportReference(property, NullableStringDecoder, DataType.NullableString)

    override fun <T> reference(property: KMutableProperty1<O, T>): Reference.FunctionExport<O, T> =
        FunctionExportReference(property)
}