package shuttle.client.exports

import shuttle.client.compiler.references.WritableVariable
import shuttle.value.ValueType

internal interface ExportResolver {

    fun <T> createVariable(
        export: NamedExport<T>,
        type: ValueType<T>
    ): WritableVariable<T>
}