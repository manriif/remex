package shuttle.server.fault

import shuttle.server.adapter.ArgumentReader
import shuttle.server.adapter.ResultWriter
import shuttle.utils.closeable.CloseableScope
import kotlin.reflect.KClass

internal class ServerFaultRegistrarImpl(
    private val serviceId: String,
    private val faults: MutableList<ServerFault<*>>,
    private val scope: CloseableScope
) : ServerFaultRegistrar {

    override fun <Model : Any> create(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        read: (arguments: ArgumentReader) -> Model,
        write: (model: Model, results: ResultWriter) -> Unit,
        match: (throwable: Throwable) -> Model?,
        reconstruct: (model: Model, cause: Throwable?) -> Throwable
    ) {
        val fault = ServerFault.Concrete(
            service = serviceId,
            name = name,
            signature = signature,
            model = model,
            parentModel = parent,
            write = write,
            read = read,
            match = match,
            reconstruct = reconstruct
        )

        add(fault)
    }

    override fun <Model : Any> createAbstract(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        write: (model: Model, results: ResultWriter) -> Unit
    ) {
        add(ServerFault.Abstract(serviceId, name, signature, model, parent, write))
    }

    private fun add(fault: ServerFault<*>) = scope.notClosed({ "Registrar is closed" }) {
        require(faults.none { it.name == fault.name }) {
            "Service $serviceId declares the fault ${fault.name} twice"
        }

        faults += fault
    }
}
