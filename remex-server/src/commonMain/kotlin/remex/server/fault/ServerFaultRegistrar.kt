package remex.server.fault

import remex.annotation.RemexGeneratedApi
import remex.server.adapter.ResourceArgumentReader
import remex.server.adapter.FunctionResultWriter
import kotlin.reflect.KClass

/**
 * Registers the faults of a service.
 */
@RemexGeneratedApi
public interface ServerFaultRegistrar<Service> {

    /**
     * Registers a concrete fault.
     *
     * [match] gives the model of a throwable that the fault fits, or `null`. [reconstruct] gives
     * the throwable that a function sees when a stream that it reads fails with the fault. Both
     * get the instance of the service that their session bound.
     */
    public fun <Model : Any> register(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        read: (arguments: ResourceArgumentReader) -> Model,
        write: (model: Model, results: FunctionResultWriter) -> Unit,
        match: (service: Service, throwable: Throwable) -> Model?,
        reconstruct: (service: Service, model: Model, cause: Throwable?) -> Throwable
    )

    /**
     * Registers an abstract fault, which is caught but never created nor sent. So it is never
     * read, matched nor rebuilt.
     */
    public fun <Model : Any> registerAbstract(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        write: (model: Model, results: FunctionResultWriter) -> Unit
    )
}
