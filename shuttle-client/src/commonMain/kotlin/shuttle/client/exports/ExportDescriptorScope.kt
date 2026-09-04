package shuttle.client.exports

import shuttle.client.compiler.references.WritableVariable
import shuttle.closeable.UnsafeCloseableScope
import shuttle.codec.Descriptor
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ExportDescriptorScope<Output>(
    private val resolver: ExportResolver,
    private val variables: MutableList<WritableVariable<*>>,
    private val exports: MutableList<NamedExport<*>>
) : Descriptor.Scope<Output>,
    UnsafeCloseableScope() {

    private fun <T> export(
        property: KProperty1<Output, T>,
        type: ValueType<T>,
    ) {
        val export = NamedExport<T>(property.name)
        variables.add(resolver.createVariable(export, type))
        exports.add(export)
    }

    override fun declare(property: KProperty1<Output, Boolean>) =
        export(property, ValueType.OfBoolean)

    override fun declare(property: KProperty1<Output, Byte>) =
        export(property, ValueType.OfByte)

    override fun declare(property: KProperty1<Output, Short>) =
        export(property, ValueType.OfShort)

    override fun declare(property: KProperty1<Output, Int>) =
        export(property, ValueType.OfInt)

    override fun declare(property: KProperty1<Output, Long>) =
        export(property, ValueType.OfLong)

    override fun declare(property: KProperty1<Output, Float>) =
        export(property, ValueType.OfFloat)

    override fun declare(property: KProperty1<Output, Double>) =
        export(property, ValueType.OfDouble)

    override fun declare(property: KProperty1<Output, Char>) =
        export(property, ValueType.OfChar)

    override fun declare(property: KProperty1<Output, String>) =
        export(property, ValueType.OfString)

    override fun declare(property: KProperty1<Output, String?>) =
        export(property, ValueType.OfNullableString)

    override fun declare(property: KProperty1<Output, ByteArray>) =
        export(property, ValueType.OfByteArray)
}