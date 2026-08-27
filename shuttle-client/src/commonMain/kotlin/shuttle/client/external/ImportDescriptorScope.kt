package shuttle.client.external

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.references.VariableImpl
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.DataType
import kotlin.reflect.KProperty1

internal class ImportDescriptorScope<ExtImports, InImports>(
    private val compilation: Compilation<ExtImports>,
    private val variables: MutableList<VariableImpl<*>>,
    private val getter: ImportGetter<ExtImports, InImports>
) : ImportDescriptor.Scope<InImports>,
    UnsafeCloseableScope() {

    private fun <T> import(
        property: KProperty1<InImports, T>,
        dataType: DataType<T>
    ): Unit = notClosed {
        val childGetter = getter[property]

        variables.add(
            compilation.createVariable(
                name = childGetter.name,
                resolver = ImportResolver(
                    getter = childGetter,
                    dataType = dataType
                )
            )
        )
    }

    override fun import(property: KProperty1<InImports, Boolean>) =
        import(property, DataType.OfBoolean)

    override fun import(property: KProperty1<InImports, Byte>) =
        import(property, DataType.OfByte)

    override fun import(property: KProperty1<InImports, Short>) =
        import(property, DataType.OfShort)

    override fun import(property: KProperty1<InImports, Int>) =
        import(property, DataType.OfInt)

    override fun import(property: KProperty1<InImports, Long>) =
        import(property, DataType.OfLong)

    override fun import(property: KProperty1<InImports, Float>) =
        import(property, DataType.OfFloat)

    override fun import(property: KProperty1<InImports, Double>) =
        import(property, DataType.OfDouble)

    override fun import(property: KProperty1<InImports, ByteArray>) =
        import(property, DataType.OfByteArray)

    override fun import(property: KProperty1<InImports, String>) =
        import(property, DataType.OfString)

    override fun import(property: KProperty1<InImports, String?>) =
        import(property, DataType.OfNullableString)
}