package shuttle.reference

import kotlin.reflect.KProperty1
import shuttle.adapter.Converter
import shuttle.adapter.ExportAdapter
import shuttle.adapter.Exporter
import shuttle.adapter.self

// Adapt a nullable collection of an output, behind its presence, from the adapter of its
// elements. Shuttle uses them like the companion of a nullable model. StreamAdapter imports one.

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

// An array of the element type needs its class, which the generated code gives through toArray.
public class ArrayExportAdapter<T, E>(
    private val element: ExportAdapter<E, T>,
    private val toArray: (List<T>) -> Array<T>
) : ExportAdapter<ArrayReference<E>, Array<T>> {

    override fun Exporter<ArrayReference<E>>.describe(): ArrayReference<E> =
        exportArray(self(), element)

    override fun Converter.convert(export: ArrayReference<E>): Array<T> =
        toArray(export.arrayValue(element))
}

// The value itself, for a type parameter that has no property reference of its own.
@Suppress("UNCHECKED_CAST")
private fun <T> self(): KProperty1<T, T> = Any?::self as KProperty1<T, T>
