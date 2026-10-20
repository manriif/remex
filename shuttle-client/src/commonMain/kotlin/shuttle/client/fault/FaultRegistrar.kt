package shuttle.client.fault

import shuttle.adapter.ExportAdapter
import shuttle.client.dsl.flow.Catchable

public interface FaultRegistrar {

    public fun <Model : Any, Transfer : Any> create(
        name: String,
        signature: Long,
        adapter: ExportAdapter<Transfer, Model>,
        handler: FaultHandler<Model>
    ): Catchable<Model, Transfer>
}