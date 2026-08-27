package shuttle.client.external

import shuttle.codec.Encoder
import shuttle.value.DataType

internal class ImportResolver<Imports, T>(
    val getter: ImportGetter<Imports, T>,
    val dataType: DataType<T>
) {

    fun encode(scope: Encoder.Scope, imports: Imports) {
        with(dataType) {
            scope.encode(getter.get(imports))
        }
    }
}