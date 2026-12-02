package remex.client.fault

import remex.adapter.ExportDescriptor
import remex.adapter.InOutAdapter
import remex.annotation.RemexGeneratedApi
import kotlin.reflect.KClass

/**
 * Registers the faults of a client service. The generated stub of the service calls it.
 */
@RemexGeneratedApi
public interface ClientFaultRegistrar {

    /**
     * Registers a concrete fault, which the client rebuilds when it receives it, and sends when a
     * stream that it feeds fails, so [adapter] carries it both ways. The matcher gives null for a
     * throwable that the fault does not fit.
     */
    public fun <Model : Any, Export : Any> register(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        adapter: InOutAdapter<Model, Export>,
        reconstructor: FaultReconstructor<Model>,
        match: (throwable: Throwable) -> Model?
    ): ConcreteCatchable<Model, Export>

    /**
     * Registers an abstract fault, which programs catch but which never crosses on its own, so it
     * is neither converted, rebuilt nor matched.
     */
    public fun <Model : Any, Export : Any> registerAbstract(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        exportDescriptor: ExportDescriptor<Export>
    ): Catchable<Model, Export>
}