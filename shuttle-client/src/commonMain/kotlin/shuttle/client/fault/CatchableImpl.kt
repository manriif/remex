package shuttle.client.fault

import shuttle.adapter.ExportAdapter

internal class CatchableImpl<Model, Export>(
    val name: String,
    val namespace: Short,
    val identifier: Short,
    val exportAdapter: ExportAdapter<Export, Model>,
    val reconstructor: FaultReconstructor<Model>
) : Catchable<Model, Export> {

    companion object {

        val <M, T> Catchable<M, T>.impl: CatchableImpl<M, T>
            get() = when (this) {
                is CatchableImpl -> this
            }
    }
}