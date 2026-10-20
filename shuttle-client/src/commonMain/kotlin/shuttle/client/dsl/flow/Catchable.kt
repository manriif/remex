package shuttle.client.dsl.flow

import shuttle.adapter.ExportAdapter
import shuttle.client.fault.FaultHandler

public class Catchable<Model, Transfer> internal constructor(
    internal val name: String,
    internal val namespace: Short,
    internal val identifier: Short,
    internal val adapter: ExportAdapter<Transfer, Model>,
    internal val handler: FaultHandler<Model>
)