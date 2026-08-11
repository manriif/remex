package shuttle.client.function

import shuttle.client.program.ImportVariable
import shuttle.client.program.VariableRegistry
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

internal class ImportDescriptorScope<Imports>(
    private val registry: VariableRegistry<Imports, *>
) : ImportDescriptor.Scope<Imports>,
    UnsafeCloseableScope() {

    private fun <T> import(
        property: KProperty1<Imports, T>,
        encoder: Encoder<T>,
        dataType: DataType
    ) {
        registry.importVariable { index ->
            ImportVariable(index, dataType, property, encoder)
        }
    }

    override fun import(property: KProperty1<Imports, Boolean>) =
        import(property, BooleanEncoder, DataType.Boolean)

    override fun import(property: KProperty1<Imports, Byte>) =
        import(property, ByteEncoder, DataType.Byte)

    override fun import(property: KProperty1<Imports, Short>) =
        import(property, ShortEncoder, DataType.Short)

    override fun import(property: KProperty1<Imports, Int>) =
        import(property, IntEncoder, DataType.Int)

    override fun import(property: KProperty1<Imports, Long>) =
        import(property, LongEncoder, DataType.Long)

    override fun import(property: KProperty1<Imports, Float>) =
        import(property, FloatEncoder, DataType.Float)

    override fun import(property: KProperty1<Imports, Double>) =
        import(property, DoubleEncoder, DataType.Double)

    override fun import(property: KProperty1<Imports, ByteArray>) =
        import(property, ByteArrayEncoder, DataType.ByteArray)

    override fun import(property: KProperty1<Imports, String>) =
        import(property, StringEncoder, DataType.String)

    override fun import(property: KProperty1<Imports, String?>) =
        import(property, NullableStringEncoder, DataType.NullableString)
}