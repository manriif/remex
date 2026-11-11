package shuttle.reference

import kotlin.reflect.KProperty1
import kotlinx.coroutines.flow.Flow
import shuttle.adapter.Converter
import shuttle.adapter.ExportAdapter
import shuttle.adapter.Exporter
import shuttle.adapter.self

// Adapt a nullable collection, map or flow of an output, behind its presence, from the adapter of
// its elements. Shuttle uses them like the companion of a nullable model. StreamAdapter imports
// one.

public class ListExportAdapter<T, E>(
    private val element: ExportAdapter<E, T>
) : ExportAdapter<ListReference<E>, List<T>> {

    override fun Exporter<ListReference<E>>.describe(): ListReference<E> =
        exportList(self(), element)

    override fun Converter.convert(export: ListReference<E>): List<T> = export.listValue(element)
}

public class SetExportAdapter<T, E>(
    private val element: ExportAdapter<E, T>
) : ExportAdapter<SetReference<E>, Set<T>> {

    override fun Exporter<SetReference<E>>.describe(): SetReference<E> =
        exportSet(self(), element)

    override fun Converter.convert(export: SetReference<E>): Set<T> = export.setValue(element)
}

public class MapExportAdapter<K, KE, V, VE>(
    private val key: ExportAdapter<KE, K>,
    private val value: ExportAdapter<VE, V>
) : ExportAdapter<MapReference<KE, VE>, Map<K, V>> {

    override fun Exporter<MapReference<KE, VE>>.describe(): MapReference<KE, VE> =
        exportMap(self(), key, value)

    override fun Converter.convert(export: MapReference<KE, VE>): Map<K, V> =
        export.mapValue(key, value)
}

public class FlowExportAdapter<T, E>(
    private val element: ExportAdapter<E, T>
) : ExportAdapter<FlowReference<E>, Flow<T>> {

    override fun Exporter<FlowReference<E>>.describe(): FlowReference<E> =
        exportFlow(self(), element)

    override fun Converter.convert(export: FlowReference<E>): Flow<T> = export.flowValue(element)
}

// A nullable element of an output, behind its presence, from the adapter of what it holds.
public class OptionalExportAdapter<T, E>(
    private val adapter: ExportAdapter<E, T>
) : ExportAdapter<OptionalReference<E>, T?> {

    override fun Exporter<OptionalReference<E>>.describe(): OptionalReference<E> =
        exportOptionalModel(self(), adapter)

    override fun Converter.convert(export: OptionalReference<E>): T? =
        export.optionalModelValue(adapter)
}

// An array of the element type needs its class, or is a primitive array like IntArray, which the
// generated code builds through toArray.
public class ArrayExportAdapter<T, E, A>(
    private val element: ExportAdapter<E, T>,
    private val toArray: (List<T>) -> A
) : ExportAdapter<ArrayReference<E>, A> {

    override fun Exporter<ArrayReference<E>>.describe(): ArrayReference<E> =
        exportArray(self(), element)

    override fun Converter.convert(export: ArrayReference<E>): A =
        toArray(export.arrayValue(element))
}

// The value itself, for a type parameter that has no property reference of its own.
@Suppress("UNCHECKED_CAST")
private fun <T> self(): KProperty1<T, T> = Any?::self as KProperty1<T, T>
