package shuttle.server.composite

import shuttle.server.adapter.ResourceArgumentReader
import shuttle.utils.closeable.CloseableScope

internal class ServerCompositeRegistrarImpl(
    private val serviceId: String,
    private val composites: MutableMap<Long, ServerComposite>,
    private val scope: CloseableScope
) : ServerCompositeRegistrar {

    override fun create(
        key: Long,
        text: (transfer: ResourceArgumentReader) -> String,
        order: CompositeOrder<*>?
    ) = scope.notClosed({ "Registrar is closed" }) {
        require(composites.put(key, ServerComposite(text, order)) == null) {
            "Service $serviceId declares the composite $key twice"
        }
    }
}
