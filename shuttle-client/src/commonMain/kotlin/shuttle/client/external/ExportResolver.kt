package shuttle.client.external

import shuttle.codec.Decoder
import kotlin.reflect.KMutableProperty1

internal class ExportResolver<Exports, T>(
    private val property: KMutableProperty1<Exports, T>,
    private val decoder: Decoder<T>
) {

    fun Decoder.Scope.decode(exports: Exports) {
        property.set(exports, with(decoder) {
            decode()
        })
    }
}