package shuttle.client.exports

import kotlin.jvm.JvmInline

@JvmInline
internal value class NamedExport<T>(val name: String) : Export<T>

internal class CompositeExport<E, T>(
    val export: E,
    val exporter: Exporter<E, T>,
    val exports: List<Export<*>>
) : Export<T>