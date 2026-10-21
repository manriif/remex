package shuttle.client.dsl.flow

import shuttle.adapter.ExportAdapter
import shuttle.client.fault.FaultHandler

internal class CatchableImpl<Model, Transfer>(
    val name: String,
    val namespace: Short,
    val identifier: Short,
    val adapter: ExportAdapter<Transfer, Model>,
    val handler: FaultHandler<Model>
) : Catchable<Model, Transfer> {

    companion object {

        val <M, T> Catchable<M, T>.impl: CatchableImpl<M, T>
            get() = when (this) {
                is CatchableImpl -> this
            }
    }
}