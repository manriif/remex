package shuttle.client.external

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.references.Exportable
import shuttle.client.compiler.references.VariableImpl
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ExportDescriptorScope<Exports>(
    private val compilation: Compilation<*>,

    private val variables: MutableList<VariableImpl<*, *>>
) : ExportDescriptor.Scope<Exports>,
    UnsafeCloseableScope() {

    private fun <T> export(
        property: KProperty1<Exports, T>,
        type: ValueType<T>
    ): Exportable<T> {
        variables.add(compilation.createVariable(property.name) {
        })
    }

    override fun export(property: KProperty1<Exports, Boolean>): Exportable<Boolean> =
        export(property, ValueType.OfBoolean)

    override fun export(property: KProperty1<Exports, Byte>): Exportable<Byte> =
        export(property, ValueType.OfByte)

    override fun export(property: KProperty1<Exports, Short>): Exportable<Short> =
        export(property, ValueType.OfShort)

    override fun export(property: KProperty1<Exports, Int>): Exportable<Int> =
        export(property, ValueType.OfInt)

    override fun export(property: KProperty1<Exports, Long>): Exportable<Long> =
        export(property, ValueType.OfLong)

    override fun export(property: KProperty1<Exports, Float>): Exportable<Float> =
        export(property, ValueType.OfFloat)

    override fun export(property: KProperty1<Exports, Double>): Exportable<Double> =
        export(property, ValueType.OfDouble)

    override fun export(property: KProperty1<Exports, ByteArray>): Exportable<ByteArray> =
        export(property, ValueType.OfByteArray)

    override fun export(property: KProperty1<Exports, String>): Exportable<String> =
        export(property, ValueType.OfString)

    override fun export(property: KProperty1<Exports, String?>): Exportable<String?> =
        export(property, ValueType.OfNullableString)
}