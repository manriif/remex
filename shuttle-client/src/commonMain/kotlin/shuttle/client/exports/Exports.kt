package shuttle.client.exports

import kotlin.jvm.JvmInline

@JvmInline
internal value class LabelledExport<T>(val label: String) : Export<T>

internal class CompositeExport<E, T>(
    val export: E,
    val mapper: ExportMapper<E, T>,
    val exports: List<LabelledExport<*>>
) : Export<T>