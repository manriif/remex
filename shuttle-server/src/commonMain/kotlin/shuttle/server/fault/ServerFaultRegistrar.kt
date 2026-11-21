package shuttle.server.fault

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.server.adapter.ResourceArgumentReader
import shuttle.server.adapter.FunctionResultWriter
import kotlin.reflect.KClass

@ShuttleGeneratedApi
public interface ServerFaultRegistrar<Service> {

    // The matcher gives null for a throwable the fault does not fit.
    // The reconstruction gives the throwable a function sees when a stream it reads fails with
    // the fault. Both get the instance of the service their session bound.
    public fun <Model : Any> create(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        read: (arguments: ResourceArgumentReader) -> Model,
        write: (model: Model, results: FunctionResultWriter) -> Unit,
        match: (service: Service, throwable: Throwable) -> Model?,
        reconstruct: (service: Service, model: Model, cause: Throwable?) -> Throwable
    )

    // An abstract fault is caught but never created or sent, so it is neither read, matched nor
    // rebuilt.
    public fun <Model : Any> createAbstract(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        write: (model: Model, results: FunctionResultWriter) -> Unit
    )
}
