package shuttle.client.external

import shuttle.client.reference.ImportGetter
import shuttle.client.reference.ImportVariable
import shuttle.client.reference.ImportResolver
import shuttle.client.reference.ValueResolver
import shuttle.client.reference.Variable
import shuttle.client.reference.VariableRegistry
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.DataType
import kotlin.reflect.KProperty1

internal class ImportDescriptorScope<ExtImports, Imports>(
    private val registry: VariableRegistry<ExtImports, *>,
    private val variables: MutableList<Variable<*>>,
    private val resolver: ValueResolver<ExtImports, Imports>,
    private val parentName: String
) : ImportDescriptor.Scope<Imports>,
    UnsafeCloseableScope() {

    private fun <T> import(
        property: KProperty1<Imports, T>,
        dataType: DataType<T>
    ): Unit = notClosed {
        variables.add(registry.add {
            ImportVariable(
                name = "${parentName}.${property.name}",
                dataType = dataType,
                resolver = ImportResolver(
                    reader = ImportGetter.Property(
                        resolver = resolver,
                        property = property
                    ),
                    encoder = dataType
                )
            )
        }.variable)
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