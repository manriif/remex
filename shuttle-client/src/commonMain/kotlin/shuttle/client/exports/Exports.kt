package shuttle.client.exports

import kotlin.jvm.JvmInline

@JvmInline
internal value class NamedExport<T>(val name: String) : Export<T>

internal class CompositeExport<T>(): Export<T>