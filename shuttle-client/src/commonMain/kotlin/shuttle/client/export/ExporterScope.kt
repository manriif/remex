package shuttle.client.export

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.variables.VariableBase
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ExporterScope<Import, Export>(
    private val compilation: Compilation<Import>,
    private val variables: MutableList<VariableBase.Exported<*, *>>
) : Exporter.Scope<Export>,
    UnsafeCloseableScope() {

    private fun <T> declare(
        property: KProperty1<Export, T>,
        type: ValueType<T>
    ): shuttle.client.export.Export<T> {
        val variable = compilation.createExportedVariable(property.name, type)
        variables.add(variable)
        return ExportImpl(variable.marker)
    }

    override fun declare(property: KProperty1<Export, Boolean>): shuttle.client.export.Export<Boolean> =
        declare(property, ValueType.OfBoolean)

    override fun declare(property: KProperty1<Export, Byte>): shuttle.client.export.Export<Byte> =
        declare(property, ValueType.OfByte)

    override fun declare(property: KProperty1<Export, Short>): shuttle.client.export.Export<Short> =
        declare(property, ValueType.OfShort)

    override fun declare(property: KProperty1<Export, Int>): shuttle.client.export.Export<Int> =
        declare(property, ValueType.OfInt)

    override fun declare(property: KProperty1<Export, Long>): shuttle.client.export.Export<Long> =
        declare(property, ValueType.OfLong)

    override fun declare(property: KProperty1<Export, Float>): shuttle.client.export.Export<Float> =
        declare(property, ValueType.OfFloat)

    override fun declare(property: KProperty1<Export, Double>): shuttle.client.export.Export<Double> =
        declare(property, ValueType.OfDouble)

    override fun declare(property: KProperty1<Export, ByteArray>): shuttle.client.export.Export<ByteArray> =
        declare(property, ValueType.OfByteArray)

    override fun declare(property: KProperty1<Export, String>): shuttle.client.export.Export<String> =
        declare(property, ValueType.OfString)

    override fun declare(property: KProperty1<Export, String?>): shuttle.client.export.Export<String?> =
        declare(property, ValueType.OfNullableString)
}