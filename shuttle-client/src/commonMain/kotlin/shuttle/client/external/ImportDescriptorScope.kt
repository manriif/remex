package shuttle.client.external

import shuttle.client.program.variable.ImportVariable
import shuttle.client.program.variable.VariableRegistry
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.DataType
import kotlin.reflect.KProperty1

internal class ImportDescriptorScope<Imports>(
    private val registry: VariableRegistry<Imports, *>
) : ImportDescriptor.Scope<Imports>,
    UnsafeCloseableScope() {

    private fun <T> import(
        property: KProperty1<Imports, T>,
        dataType: DataType<T>
    ) {
        registry.add { ImportVariable(property.name, dataType, property) }
    }

    override fun import(property: KProperty1<Imports, Boolean>) =
        import(property, DataType.OfBoolean)

    override fun import(property: KProperty1<Imports, Byte>) =
        import(property, DataType.OfByte)

    override fun import(property: KProperty1<Imports, Short>) =
        import(property, DataType.OfShort)

    override fun import(property: KProperty1<Imports, Int>) =
        import(property, DataType.OfInt)

    override fun import(property: KProperty1<Imports, Long>) =
        import(property, DataType.OfLong)

    override fun import(property: KProperty1<Imports, Float>) =
        import(property, DataType.OfFloat)

    override fun import(property: KProperty1<Imports, Double>) =
        import(property, DataType.OfDouble)

    override fun import(property: KProperty1<Imports, ByteArray>) =
        import(property, DataType.OfByteArray)

    override fun import(property: KProperty1<Imports, String>) =
        import(property, DataType.OfString)

    override fun import(property: KProperty1<Imports, String?>) =
        import(property, DataType.OfNullableString)
}