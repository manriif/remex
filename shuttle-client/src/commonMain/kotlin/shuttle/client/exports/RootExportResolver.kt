package shuttle.client.exports

import shuttle.value.ValueType

internal class RootExportResolver(private val pushMap: PushMap) : ExportResolver {

    override fun <T> export(
        name: String,
        type: ValueType<T>
    ): NamedExport<T> = pushMap.export(name, type)
}