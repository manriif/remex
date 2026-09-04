package shuttle.client.exports

import shuttle.client.compiler.references.WritableVariable
import shuttle.value.ValueType

internal class PushExportResolver(private val pushMap: PushMap) : ExportResolver {

    override fun <T> createVariable(
        export: NamedExport<T>,
        type: ValueType<T>
    ): WritableVariable<T> = pushMap.register(export, type)
}