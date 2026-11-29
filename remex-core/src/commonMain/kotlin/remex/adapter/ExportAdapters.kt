package remex.adapter

import kotlinx.coroutines.flow.Flow
import remex.annotation.RemexGeneratedApi
import remex.reference.ArrayReference
import remex.reference.FlowReference
import remex.reference.ListReference
import remex.reference.MapReference
import remex.reference.OptionalReference
import remex.reference.SetReference

/**
 * Adapts a nullable list of an output, behind its presence, from the adapter of its elements.
 * Remex uses it like the companion of a nullable model.
 */
@RemexGeneratedApi
public class ListExportAdapter<T, E>(
    private val element: ExportAdapter<E, T>
) : ExportAdapter<ListReference<E>, List<T>> {

    override fun Exporter<ListReference<E>>.describe(): ListReference<E> =
        exportList(self(), element)

    override fun Converter.convert(export: ListReference<E>): List<T> = export.listValue(element)
}

/**
 * Adapts a nullable set of an output, behind its presence, from the adapter of its elements.
 * Remex uses it like the companion of a nullable model.
 */
@RemexGeneratedApi
public class SetExportAdapter<T, E>(
    private val element: ExportAdapter<E, T>
) : ExportAdapter<SetReference<E>, Set<T>> {

    override fun Exporter<SetReference<E>>.describe(): SetReference<E> =
        exportSet(self(), element)

    override fun Converter.convert(export: SetReference<E>): Set<T> = export.setValue(element)
}

/**
 * Adapts a nullable map of an output, behind its presence, from the adapters of its keys and
 * values. Remex uses it like the companion of a nullable model.
 */
@RemexGeneratedApi
public class MapExportAdapter<K, KE, V, VE>(
    private val key: ExportAdapter<KE, K>,
    private val value: ExportAdapter<VE, V>
) : ExportAdapter<MapReference<KE, VE>, Map<K, V>> {

    override fun Exporter<MapReference<KE, VE>>.describe(): MapReference<KE, VE> =
        exportMap(self(), key, value)

    override fun Converter.convert(export: MapReference<KE, VE>): Map<K, V> =
        export.mapValue(key, value)
}

/**
 * Adapts a nullable array of an output, behind its presence, from the adapter of its elements.
 *
 * An array of the element type needs its class, or is a primitive array like an `IntArray`, so
 * the generated code builds it through [toArray].
 */
@RemexGeneratedApi
public class ArrayExportAdapter<T, E, A>(
    private val element: ExportAdapter<E, T>,
    private val toArray: (List<T>) -> A
) : ExportAdapter<ArrayReference<E>, A> {

    override fun Exporter<ArrayReference<E>>.describe(): ArrayReference<E> =
        exportArray(self(), element)

    override fun Converter.convert(export: ArrayReference<E>): A =
        toArray(export.arrayValue(element))
}

/**
 * Adapts a nullable flow of an output, behind its presence, from the adapter of its elements.
 * Remex uses it like the companion of a nullable model.
 */
@RemexGeneratedApi
public class FlowExportAdapter<T, E>(
    private val element: ExportAdapter<E, T>
) : ExportAdapter<FlowReference<E>, Flow<T>> {

    override fun Exporter<FlowReference<E>>.describe(): FlowReference<E> =
        exportFlow(self(), element)

    override fun Converter.convert(export: FlowReference<E>): Flow<T> = export.flowValue(element)
}

/**
 * Adapts a nullable element of an output, behind its presence, from the adapter of what it holds.
 */
@RemexGeneratedApi
public class OptionalExportAdapter<T, E>(
    private val adapter: ExportAdapter<E, T>
) : ExportAdapter<OptionalReference<E>, T?> {

    override fun Exporter<OptionalReference<E>>.describe(): OptionalReference<E> =
        exportOptionalModel(self(), adapter)

    override fun Converter.convert(export: OptionalReference<E>): T? =
        export.optionalModelValue(adapter)
}
