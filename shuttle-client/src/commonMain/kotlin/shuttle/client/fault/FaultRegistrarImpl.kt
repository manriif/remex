package shuttle.client.fault

import shuttle.adapter.ExportAdapter
import shuttle.client.dsl.flow.Catchable
import shuttle.client.dsl.flow.CatchableImpl
import shuttle.client.service.NamedSignature
import shuttle.closeable.CloseableScope
import shuttle.toShortChecking

internal class FaultRegistrarImpl(
    private val signatures: MutableList<NamedSignature>,
    private val namespace: Short,
    private val scope: CloseableScope
) : FaultRegistrar {

    override fun <Model : Any, Transfer : Any> create(
        name: String,
        signature: Long,
        adapter: ExportAdapter<Transfer, Model>,
        handler: FaultHandler<Model>
    ): Catchable<Model, Transfer> = scope.notClosed({ "Registrar is closed" }) {
        val identifier = signatures.size.toShortChecking()
        signatures.add(NamedSignature(name, signature))

        CatchableImpl(
            name = name,
            namespace = namespace,
            identifier = identifier,
            adapter = adapter,
            handler = handler
        )
    }
}