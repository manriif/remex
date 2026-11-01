package shuttle.client.fault

import shuttle.adapter.ExportAdapter
import shuttle.adapter.ExportDescriptor
import shuttle.annotation.ShuttleGeneratedApi
import kotlin.reflect.KClass

@ShuttleGeneratedApi
public interface ClientFaultRegistrar {

    public fun <Model : Any, Export : Any> create(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        exportAdapter: ExportAdapter<Export, Model>,
        reconstructor: FaultReconstructor<Model>
    ): ConcreteCatchable<Model, Export>

    // An abstract fault is caught but never received, so it is neither converted nor rebuilt.
    public fun <Model : Any, Export : Any> createAbstract(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        exportDescriptor: ExportDescriptor<Export>
    ): Catchable<Model, Export>
}