package shuttle.client.exports

import shuttle.client.compiler.reference.Reference.Primitive
import shuttle.closeable.UnsafeCloseableScope
import kotlin.reflect.KProperty1

internal class ExportMapperPropertyScope<E, O>(
    private val export: E,
    private val exportReferences: Map<in LabelledExport<*>, Primitive<*, *>>,
    private val propertyReferences: MutableMap<KProperty1<O, *>, Primitive<*, *>>
) : UnsafeCloseableScope(),
    ExportMapper.PropertyScope<E, O> {

    override fun <T> associate(
        outputProperty: KProperty1<O, T>,
        exportProperty: KProperty1<E, Export<T>>
    ) {
        val actualExport = exportProperty.get(export)

        propertyReferences[outputProperty] = checkNotNull(exportReferences[actualExport]) {
            "No exported reference found for property $exportProperty"
        }
    }
}