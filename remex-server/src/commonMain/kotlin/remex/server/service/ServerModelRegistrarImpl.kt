package remex.server.service

import remex.utils.closeable.CloseableScope

internal class ServerModelRegistrarImpl(
    private val serviceId: String,
    private val models: MutableMap<Long, RegisteredModel>,
    private val scope: CloseableScope
) : ServerModelRegistrar {

    override fun register(key: Long, name: String, fields: List<Long>, names: List<String>) =
        scope.notClosed({ "Registrar is closed" }) {
            require(models.put(key, RegisteredModel(name, fields, names)) == null) {
                "Service $serviceId declares the model $name twice"
            }
        }
}
