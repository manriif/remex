package shuttle.client.fault

import shuttle.adapter.ExportAdapter

public interface FaultRegistrar {

    public fun <Model : Any, Export : Any> create(
        name: String,
        signature: Long,
        exportAdapter: ExportAdapter<Export, Model>,
        reconstructor: FaultReconstructor<Model>
    ): Catchable<Model, Export>
}