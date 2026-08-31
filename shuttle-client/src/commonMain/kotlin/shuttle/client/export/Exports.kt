package shuttle.client.export

import kotlin.jvm.JvmInline

@JvmInline
internal value class ExportMarker(val name: String)

@JvmInline
internal value class ExportImpl<T>(val marker: ExportMarker) : Export<T>