package shuttle.client.import

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.references.Variable
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ImporterScope<Imports>(
    private val compilation: Compilation<Imports>,
    private val mapper: ImportMapper<Imports, Imports>,
    private val variables: MutableList<Variable.Loadable<*, *>>
) : Importer.Scope<Imports>,
    UnsafeCloseableScope() {

    private fun <T> declare(
        property: KProperty1<Imports, T>,
        type: ValueType<T>
    ): Unit = notClosed {
        variables.add(
            compilation.createImportedVariable(
                name = property.name,
                type = type,
                mapper = mapper[property],
            )
        )
    }

    override fun declare(property: KProperty1<Imports, Boolean>) =
        declare(property, ValueType.OfBoolean)

    override fun declare(property: KProperty1<Imports, Byte>) =
        declare(property, ValueType.OfByte)

    override fun declare(property: KProperty1<Imports, Short>) =
        declare(property, ValueType.OfShort)

    override fun declare(property: KProperty1<Imports, Int>) =
        declare(property, ValueType.OfInt)

    override fun declare(property: KProperty1<Imports, Long>) =
        declare(property, ValueType.OfLong)

    override fun declare(property: KProperty1<Imports, Float>) =
        declare(property, ValueType.OfFloat)

    override fun declare(property: KProperty1<Imports, Double>) =
        declare(property, ValueType.OfDouble)

    override fun declare(property: KProperty1<Imports, ByteArray>) =
        declare(property, ValueType.OfByteArray)

    override fun declare(property: KProperty1<Imports, String>) =
        declare(property, ValueType.OfString)

    override fun declare(property: KProperty1<Imports, String?>) =
        declare(property, ValueType.OfNullableString)
}