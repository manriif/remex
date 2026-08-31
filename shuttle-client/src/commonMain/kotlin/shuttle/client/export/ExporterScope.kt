package shuttle.client.export

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.references.Variable
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ExporterScope<Imports, Exports>(
    private val compilation: Compilation<Imports>,
    private val variables: MutableList<Variable.Exported<*, *>>
) : Exporter.Scope<Exports>,
    UnsafeCloseableScope() {

    private fun <T> declare(
        property: KProperty1<Exports, T>,
        type: ValueType<T>
    ): Export<T> {
        val variable = compilation.createExportedVariable(property.name, type)
        variables.add(variable)
        return ExportImpl(variable.marker)
    }

    override fun declare(property: KProperty1<Exports, Boolean>): Export<Boolean> =
        declare(property, ValueType.OfBoolean)

    override fun declare(property: KProperty1<Exports, Byte>): Export<Byte> =
        declare(property, ValueType.OfByte)

    override fun declare(property: KProperty1<Exports, Short>): Export<Short> =
        declare(property, ValueType.OfShort)

    override fun declare(property: KProperty1<Exports, Int>): Export<Int> =
        declare(property, ValueType.OfInt)

    override fun declare(property: KProperty1<Exports, Long>): Export<Long> =
        declare(property, ValueType.OfLong)

    override fun declare(property: KProperty1<Exports, Float>): Export<Float> =
        declare(property, ValueType.OfFloat)

    override fun declare(property: KProperty1<Exports, Double>): Export<Double> =
        declare(property, ValueType.OfDouble)

    override fun declare(property: KProperty1<Exports, ByteArray>): Export<ByteArray> =
        declare(property, ValueType.OfByteArray)

    override fun declare(property: KProperty1<Exports, String>): Export<String> =
        declare(property, ValueType.OfString)

    override fun declare(property: KProperty1<Exports, String?>): Export<String?> =
        declare(property, ValueType.OfNullableString)
}