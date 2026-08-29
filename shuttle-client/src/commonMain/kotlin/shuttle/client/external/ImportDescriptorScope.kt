package shuttle.client.external

import shuttle.client.compiler.references.Variable
import shuttle.client.compiler.references.VariableContainer
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ImportDescriptorScope<ExtImports, InImports>(
    private val container: VariableContainer<ExtImports>,
    private val extractor: ImportExtractor<ExtImports, InImports>,
    private val variables: MutableList<Variable.Loadable<*, *>>
) : ImportDescriptor.Scope<InImports>,
    UnsafeCloseableScope() {

    private fun <T> import(
        property: KProperty1<InImports, T>,
        type: ValueType<T>
    ): Unit = notClosed {
        val childExtractor = extractor[property]

        variables.add(
            container.create(
                name = childExtractor.name,
                resolver = ImportResolver(
                    extractor = childExtractor,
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