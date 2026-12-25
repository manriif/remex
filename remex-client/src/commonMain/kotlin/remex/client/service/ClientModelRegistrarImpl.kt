package remex.client.service

import remex.adapter.TwinDescriptor
import remex.utils.closeable.CloseableScope

/**
 * Each service that crosses a model has its own key for it. The server finds the order of the
 * model under any of them, so the first one stays.
 */
internal class ClientModelRegistrarImpl(
    private val models: MutableList<RegisteredModel>,
    private val ordered: MutableMap<TwinDescriptor<*>, Long>,
    private val scope: CloseableScope
) : ClientModelRegistrar {

    override fun register(
        key: Long,
        name: String,
        fields: List<Long>,
        descriptor: TwinDescriptor<*>?
    ) = scope.notClosed({ "Registrar is closed" }) {
        models += RegisteredModel(key, name, fields)

        if (descriptor != null) {
            val _ = ordered.getOrPut(descriptor) { key }
        }
    }
}
