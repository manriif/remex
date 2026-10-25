package shuttle.client.fault

import shuttle.adapter.ExportAdapter
import shuttle.utils.closeable.CloseableScope
import shuttle.toShortChecking

internal class FaultRegistrarImpl(
    private val faults: MutableList<CatchableImpl<*, *>>,
    private val namespace: Short,
    private val scope: CloseableScope
) : FaultRegistrar {

    override fun <Model : Any, Export : Any> create(
        name: String,
        signature: Long,
        exportAdapter: ExportAdapter<Export, Model>,
        reconstructor: FaultReconstructor<Model>
    ): Catchable<Model, Export> = scope.notClosed({ "Registrar is closed" }) {
        val fault = CatchableImpl(
            name = name,
            signature = signature,
            namespace = namespace,
            identifier = faults.size.toShortChecking(),
            exportAdapter = exportAdapter,
            reconstructor = reconstructor
        )

        faults.add(fault)
        fault
    }
}