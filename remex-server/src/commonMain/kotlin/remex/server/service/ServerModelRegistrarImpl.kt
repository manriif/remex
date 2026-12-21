package remex.server.service

import remex.utils.closeable.CloseableScope
import kotlin.reflect.KClass

internal class ServerModelRegistrarImpl(
    private val serviceId: String,
    private val models: MutableMap<Long, RegisteredModel>,
    private val scope: CloseableScope
) : ServerModelRegistrar {

    override fun register(
        key: Long,
        type: KClass<*>,
        name: String,
        fields: List<Long>,
        names: List<String>
    ) = scope.notClosed({ "Registrar is closed" }) {
        require(models.put(key, RegisteredModel(type, name, fields, names)) == null) {
            "Service $serviceId declares the model $name twice"
        }
    }
}
