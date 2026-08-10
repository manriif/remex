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

internal open class ImportMapperScope<I>(
    private val inputReferences: MutableList<ImportReference<I, *>>
) : ImportMapper.Scope.Extended<I>,
    UnsafeCloseableScope() {

    private fun <T> createImportReference(
        property: KProperty1<I, T>,
        encoder: Encoder<T>,
        dataType: DataType
    ): Reference.Import<I, T> {
        val reference = ImportReference(property, encoder, dataType)
        inputReferences.add(reference)
        return reference
    }

    override fun reference(property: KProperty1<I, Boolean>): Reference.Import<I, Boolean> =
        createImportReference(property, BooleanEncoder, DataType.Boolean)

    override fun reference(property: KProperty1<I, Byte>): Reference.Import<I, Byte> =
        createImportReference(property, ByteEncoder, DataType.Byte)

    override fun reference(property: KProperty1<I, Short>): Reference.Import<I, Short> =
        createImportReference(property, ShortEncoder, DataType.Short)

    override fun reference(property: KProperty1<I, Int>): Reference.Import<I, Int> =
        createImportReference(property, IntEncoder, DataType.Int)

    override fun reference(property: KProperty1<I, Long>): Reference.Import<I, Long> =
        createImportReference(property, LongEncoder, DataType.Long)

    override fun reference(property: KProperty1<I, Float>): Reference.Import<I, Float> =
        createImportReference(property, FloatEncoder, DataType.Float)

    override fun reference(property: KProperty1<I, Double>): Reference.Import<I, Double> =
        createImportReference(property, DoubleEncoder, DataType.Double)

    override fun reference(property: KProperty1<I, ByteArray>): Reference.Import<I, ByteArray> =
        createImportReference(property, ByteArrayEncoder, DataType.ByteArray)

    override fun reference(property: KProperty1<I, String>): Reference.Import<I, String> =
        createImportReference(property, StringEncoder, DataType.String)

    override fun reference(property: KProperty1<I, String?>): Reference.Import<I, String?> =
        createImportReference(property, NullableStringEncoder, DataType.NullableString)

    override fun <T> reference(property: KProperty1<I, T>): Reference.FunctionImport<I, T> =
        FunctionImportReference(property)
}