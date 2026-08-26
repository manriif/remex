package shuttle.client.external

import shuttle.client.reference.ExportVariable
import shuttle.client.reference.VariableRegistry
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.DataType
import kotlin.reflect.KMutableProperty1

internal class ExportDescriptorScope<Exports>(
    private val registry: VariableRegistry<*, Exports>,
    private val variables: MutableList<ExportVariable<Exports, *>>
) : ExportDescriptor.Scope<Exports>,
    UnsafeCloseableScope() {

    private fun <T> export(
        property: KMutableProperty1<Exports, T>,
        dataType: DataType<T>
    ) {
        variables.add(registry.add { ExportVariable(property.name, dataType, property) }.variable)
    }

    override fun export(property: KMutableProperty1<Exports, Boolean>) =
        export(property, DataType.OfBoolean)

    override fun export(property: KMutableProperty1<Exports, Byte>) =
        export(property, DataType.OfByte)

    override fun export(property: KMutableProperty1<Exports, Short>) =
        export(property, DataType.OfShort)

    override fun export(property: KMutableProperty1<Exports, Int>) =
        export(property, DataType.OfInt)

    override fun export(property: KMutableProperty1<Exports, Long>) =
        export(property, DataType.OfLong)

    override fun export(property: KMutableProperty1<Exports, Float>) =
        export(property, DataType.OfFloat)

    override fun export(property: KMutableProperty1<Exports, Double>) =
        export(property, DataType.OfDouble)

    override fun export(property: KMutableProperty1<Exports, ByteArray>) =
        export(property, DataType.OfByteArray)

    override fun export(property: KMutableProperty1<Exports, String>) =
        export(property, DataType.OfString)

    override fun export(property: KMutableProperty1<Exports, String?>) =
        export(property, DataType.OfNullableString)
}