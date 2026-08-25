package shuttle.client.external

import shuttle.codec.Encoder
import kotlin.reflect.KProperty1

internal class ImportResolver<Imports, T>(
    private val property: KProperty1<Imports, T>,
    private val encoder: Encoder<T>,
) {

    fun Encoder.Scope.encode(imports: Imports) {
        with(encoder) {
            encode(property.get(imports))
        }
    }
}