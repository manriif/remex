package shuttle.client.fault

import shuttle.adapter.ExportAdapter
import shuttle.client.adapter.decodeLeaves
import shuttle.codec.Decoder

internal class CatchableImpl<Model, Export>(
    val name: String,
    val signature: Long,
    val namespace: Short,
    val identifier: Short,
    val exportAdapter: ExportAdapter<Export, Model>,
    val reconstructor: FaultReconstructor<Model>
) : Catchable<Model, Export> {

    fun reconstruct(
        scope: Decoder.Scope,
        cause: () -> Throwable?
    ): Throwable {
        val model = exportAdapter.decodeLeaves(scope)
        return reconstructor.reconstruct(model, cause())
    }

    companion object {

        val <M, T> Catchable<M, T>.impl: CatchableImpl<M, T>
            get() = when (this) {
                is CatchableImpl -> this
            }
    }
}
