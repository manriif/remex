package remex.server.composite

import remex.server.adapter.ResourceArgumentReader
import remex.utils.closeable.CloseableScope

internal class ServerCompositeRegistrarImpl(
    private val serviceId: String,
    private val composites: MutableMap<Long, RegisteredComposite>,
    private val scope: CloseableScope
) : ServerCompositeRegistrar {

    override fun register(
        key: Long,
        text: (transfer: ResourceArgumentReader) -> String,
        order: CompositeOrder<*>?
    ) = scope.notClosed({ "Registrar is closed" }) {
        require(composites.put(key, RegisteredComposite(text, order)) == null) {
            "Service $serviceId declares the composite $key twice"
        }
    }
}
