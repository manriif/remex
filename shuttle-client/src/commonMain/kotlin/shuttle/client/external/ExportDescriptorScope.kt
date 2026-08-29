package shuttle.client.external

import shuttle.client.compiler.references.Variable
import shuttle.client.compiler.references.VariableContainer
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ExportDescriptorScope<Imports, Exports>(
    private val container: VariableContainer<Imports>,
    private val variables: MutableList<Variable.Storable<Imports, *>>
) : ExportDescriptor.Scope<Exports>,
    UnsafeCloseableScope() {

    private fun <T> export(
        property: KProperty1<Exports, T>,
        type: ValueType<T>
    ): Export<T> {
        val resolver = ExportResolver(type)
        val variable = container.create(property.name,)
        variables.add(variable)
        return resolver
    }

    override fun export(property: KProperty1<Exports, Boolean>): Export<Boolean> =
        export(property, ValueType.OfBoolean)

    override fun export(property: KProperty1<Exports, Byte>): Export<Byte> =
        export(property, ValueType.OfByte)

    override fun export(property: KProperty1<Exports, Short>): Export<Short> =
        export(property, ValueType.OfShort)

    override fun export(property: KProperty1<Exports, Int>): Export<Int> =
        export(property, ValueType.OfInt)

    override fun export(property: KProperty1<Exports, Long>): Export<Long> =
        export(property, ValueType.OfLong)

    override fun export(property: KProperty1<Exports, Float>): Export<Float> =
        export(property, ValueType.OfFloat)

    override fun export(property: KProperty1<Exports, Double>): Export<Double> =
        export(property, ValueType.OfDouble)

    override fun export(property: KProperty1<Exports, ByteArray>): Export<ByteArray> =
        export(property, ValueType.OfByteArray)

    override fun export(property: KProperty1<Exports, String>): Export<String> =
        export(property, ValueType.OfString)

    override fun export(property: KProperty1<Exports, String?>): Export<String?> =
        export(property, ValueType.OfNullableString)
}