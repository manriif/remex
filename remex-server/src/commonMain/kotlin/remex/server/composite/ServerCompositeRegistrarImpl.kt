package remex.server.composite

import remex.adapter.LeafReader
import remex.server.service.ValueOrder
import remex.utils.closeable.CloseableScope

internal class ServerCompositeRegistrarImpl(
    private val serviceId: String,
    private val composites: MutableMap<Long, RegisteredComposite>,
    private val scope: CloseableScope
) : ServerCompositeRegistrar {

    override fun register(
        key: Long,
        text: (transfer: LeafReader) -> String,
        order: ValueOrder<*>?
    ) = scope.notClosed({ "Registrar is closed" }) {
        require(composites.put(key, RegisteredComposite(text, order)) == null) {
            "Service $serviceId declares the composite $key twice"
        }
    }
}
