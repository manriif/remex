package shuttle.client.exports

import shuttle.value.ValueType

internal interface ExportResolver {

    fun <T> export(
        name: String,
        type: ValueType<T>
    ): NamedExport<T>
}