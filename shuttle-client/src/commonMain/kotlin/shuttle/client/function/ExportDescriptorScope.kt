package shuttle.client.function

import shuttle.client.program.ExportVariable
import shuttle.client.program.VariableRegistry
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

internal class ExportDescriptorScope<Exports>(
    private val registry: VariableRegistry<*, Exports>
) : ExportDescriptor.Scope<Exports>,
    UnsafeCloseableScope() {

    private fun <T> export(
        property: KMutableProperty1<Exports, T>,
        decoder: Decoder<T>,
        dataType: DataType
    ) {
        registry.exportVariable { index ->
            ExportVariable(index, dataType, property, decoder)
        }
    }

    override fun export(property: KMutableProperty1<Exports, Boolean>) =
        export(property, BooleanDecoder, DataType.Boolean)

    override fun export(property: KMutableProperty1<Exports, Byte>) =
        export(property, ByteDecoder, DataType.Byte)

    override fun export(property: KMutableProperty1<Exports, Short>) =
        export(property, ShortDecoder, DataType.Short)

    override fun export(property: KMutableProperty1<Exports, Int>) =
        export(property, IntDecoder, DataType.Int)

    override fun export(property: KMutableProperty1<Exports, Long>) =
        export(property, LongDecoder, DataType.Long)

    override fun export(property: KMutableProperty1<Exports, Float>) =
        export(property, FloatDecoder, DataType.Float)

    override fun export(property: KMutableProperty1<Exports, Double>) =
        export(property, DoubleDecoder, DataType.Double)

    override fun export(property: KMutableProperty1<Exports, ByteArray>) =
        export(property, ByteArrayDecoder, DataType.ByteArray)

    override fun export(property: KMutableProperty1<Exports, String>) =
        export(property, StringDecoder, DataType.String)

    override fun export(property: KMutableProperty1<Exports, String?>) =
        export(property, NullableStringDecoder, DataType.NullableString)
}