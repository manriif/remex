package remex.client.service

import remex.utils.closeable.CloseableScope

internal class ClientModelRegistrarImpl(
    private val models: MutableList<RegisteredModel>,
    private val scope: CloseableScope
) : ClientModelRegistrar {

    override fun register(key: Long, name: String, fields: List<Long>) =
        scope.notClosed({ "Registrar is closed" }) {
            models += RegisteredModel(key, name, fields)
        }
}
