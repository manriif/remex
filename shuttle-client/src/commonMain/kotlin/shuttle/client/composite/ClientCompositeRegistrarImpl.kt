package shuttle.client.composite

import shuttle.adapter.Mapper
import shuttle.utils.closeable.CloseableScope

// Several services may declare the same composite, always under the same key.
internal class ClientCompositeRegistrarImpl(
    private val composites: MutableMap<Mapper<*, *>, Long>,
    private val scope: CloseableScope
) : ClientCompositeRegistrar {

    override fun create(key: Long, mapper: Mapper<*, *>) =
        scope.notClosed({ "Registrar is closed" }) {
            require(composites.getOrPut(mapper) { key } == key) {
                "The composite of $mapper is declared under two keys"
            }
        }
}
