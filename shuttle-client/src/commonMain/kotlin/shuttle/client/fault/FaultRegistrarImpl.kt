package shuttle.client.fault

import shuttle.adapter.ExportAdapter
import shuttle.client.service.NamedSignature
import shuttle.closeable.CloseableScope
import shuttle.toShortChecking

internal class FaultRegistrarImpl(
    private val signatures: MutableList<NamedSignature>,
    private val namespace: Short,
    private val scope: CloseableScope
) : FaultRegistrar {

    override fun <Model : Any, Export : Any> create(
        name: String,
        signature: Long,
        exportAdapter: ExportAdapter<Export, Model>,
        reconstructor: FaultReconstructor<Model>
    ): Catchable<Model, Export> = scope.notClosed({ "Registrar is closed" }) {
        val identifier = signatures.size.toShortChecking()
        signatures.add(NamedSignature(name, signature))

        CatchableImpl(
            name = name,
            namespace = namespace,
            identifier = identifier,
            exportAdapter = exportAdapter,
            reconstructor = reconstructor
        )
    }
}