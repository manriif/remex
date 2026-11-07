package shuttle.client.fault

import shuttle.adapter.ExportDescriptor
import shuttle.adapter.TransferAdapter
import shuttle.annotation.ShuttleGeneratedApi
import kotlin.reflect.KClass

@ShuttleGeneratedApi
public interface ClientFaultRegistrar {

    // The client receives a concrete fault and sends it for a failing stream, so the adapter
    // transfers it both ways. The matcher gives null for a throwable the fault does not fit.
    public fun <Model : Any, Export : Any> create(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        adapter: TransferAdapter<Model, Export>,
        reconstructor: FaultReconstructor<Model>,
        match: (throwable: Throwable) -> Model?
    ): ConcreteCatchable<Model, Export>

    // An abstract fault is caught but never sent either way, so it is neither converted, rebuilt
    // nor matched.
    public fun <Model : Any, Export : Any> createAbstract(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        exportDescriptor: ExportDescriptor<Export>
    ): Catchable<Model, Export>
}