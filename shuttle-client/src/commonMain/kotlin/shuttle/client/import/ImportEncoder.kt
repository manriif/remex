package shuttle.client.import

import shuttle.codec.Encoder
import shuttle.codec.encode
import shuttle.value.ValueType

internal class ImportEncoder<Imports, T>(
    val mapper: ImportMapper<Imports, T>,
    val type: ValueType<T>
) {

    fun encode(scope: Encoder.Scope, imports: Imports) {
        type.encode(scope, mapper.get(imports))
    }
}