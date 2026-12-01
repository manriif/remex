package remex.client.composite

import remex.adapter.Mapper
import remex.client.service.RegisteredComposite
import remex.utils.closeable.CloseableScope

/**
 * Several services may declare the same composite, always under the same key. Each service lists
 * its own for the handshake.
 */
internal class ClientCompositeRegistrarImpl(
    private val composites: MutableMap<Mapper<*, *>, Long>,
    private val registered: MutableList<RegisteredComposite>,
    private val scope: CloseableScope
) : ClientCompositeRegistrar {

    override fun register(key: Long, name: String, mapper: Mapper<*, *>) =
        scope.notClosed({ "Registrar is closed" }) {
            require(composites.getOrPut(mapper) { key } == key) {
                "The composite of $mapper is declared under two keys"
            }

            registered += RegisteredComposite(key, name)
        }
}
