package remex.client.fault

import remex.adapter.ExportDescriptor
import remex.adapter.InOutAdapter
import remex.annotation.RemexGeneratedApi
import kotlin.reflect.KClass

/**
 * Registers the faults of a client service.
 */
@RemexGeneratedApi
public interface ClientFaultRegistrar {

    /**
     * The client receives a concrete fault and sends it for a failing stream, so the adapter
     * carries it both ways. The matcher gives null for a throwable the fault does not fit.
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
     * An abstract fault is caught but never sent either way, so it is neither converted, rebuilt
     * nor matched.
     */
    public fun <Model : Any, Export : Any> registerAbstract(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        exportDescriptor: ExportDescriptor<Export>
    ): Catchable<Model, Export>
}