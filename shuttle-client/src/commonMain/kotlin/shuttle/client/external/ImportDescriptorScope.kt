package shuttle.client.external

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.references.VariableImpl
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ImportDescriptorScope<ExtImports, InImports>(
    private val compilation: Compilation<ExtImports>,
    private val importResolver: ImportResolver<ExtImports, InImports>,
    private val variables: MutableList<VariableImpl<*, *>>
) : ImportDescriptor.Scope<InImports>,
    UnsafeCloseableScope() {

    private fun <T> import(
        property: KProperty1<InImports, T>,
        type: ValueType<T>
    ): Unit = notClosed {
        val childImporter = importResolver[property]

        variables.add(
            compilation.createVariable(
                name = childImporter.name,
                importer = Importer(
                    importResolver = childImporter,
                    type = type
                )
            )
        )
    }

    override fun import(property: KProperty1<InImports, Boolean>) =
        import(property, ValueType.OfBoolean)

    override fun import(property: KProperty1<InImports, Byte>) =
        import(property, ValueType.OfByte)

    override fun import(property: KProperty1<InImports, Short>) =
        import(property, ValueType.OfShort)

    override fun import(property: KProperty1<InImports, Int>) =
        import(property, ValueType.OfInt)

    override fun import(property: KProperty1<InImports, Long>) =
        import(property, ValueType.OfLong)

    override fun import(property: KProperty1<InImports, Float>) =
        import(property, ValueType.OfFloat)

    override fun import(property: KProperty1<InImports, Double>) =
        import(property, ValueType.OfDouble)

    override fun import(property: KProperty1<InImports, ByteArray>) =
        import(property, ValueType.OfByteArray)

    override fun import(property: KProperty1<InImports, String>) =
        import(property, ValueType.OfString)

    override fun import(property: KProperty1<InImports, String?>) =
        import(property, ValueType.OfNullableString)
}