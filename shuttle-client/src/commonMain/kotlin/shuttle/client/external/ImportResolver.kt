package shuttle.client.external

import shuttle.codec.Encoder
import shuttle.codec.encode
import shuttle.value.ValueType

internal class ImportResolver<Imports, T>(
    private val extractor: ImportExtractor<Imports, T>,
    val type: ValueType<T>
) {

    fun resolve(scope: Encoder.Scope, imports: Imports) {
        type.encode(scope, extractor.get(imports))
    }
}