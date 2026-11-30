package remex.server.fault

import remex.server.adapter.ResourceArgumentReader
import remex.server.adapter.FunctionResultWriter
import remex.utils.closeable.CloseableScope
import kotlin.reflect.KClass

internal class ServerFaultRegistrarImpl<S>(
    private val serviceId: String,
    private val faults: MutableList<RegisteredFault<*>>,
    private val bindings: MutableList<FaultBinding<*, S>>,
    private val scope: CloseableScope
) : ServerFaultRegistrar<S> {

    override fun <Model : Any> register(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        read: (arguments: ResourceArgumentReader) -> Model,
        write: (model: Model, results: FunctionResultWriter) -> Unit,
        match: (service: S, throwable: Throwable) -> Model?,
        reconstruct: (service: S, model: Model, cause: Throwable?) -> Throwable
    ) {
        val fault = RegisteredFault.Concrete(
            service = serviceId,
            name = name,
            signature = signature,
            model = model,
            parentModel = parent,
            write = write,
            read = read
        )

        add(fault)
        bindings += FaultBinding(fault, match, reconstruct)
    }

    override fun <Model : Any> registerAbstract(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        write: (model: Model, results: FunctionResultWriter) -> Unit
    ) {
        add(RegisteredFault.Abstract(serviceId, name, signature, model, parent, write))
    }

    private fun add(fault: RegisteredFault<*>) = scope.notClosed({ "Registrar is closed" }) {
        require(faults.none { it.name == fault.name }) {
            "Service $serviceId declares the fault ${fault.name} twice"
        }

        faults += fault
    }
}
