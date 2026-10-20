package shuttle.client.fault

import shuttle.adapter.ExportAdapter
import shuttle.client.dsl.flow.Catchable
import shuttle.closeable.UnsafeCloseableScope
import shuttle.toShortChecking

internal class FaultRegistrarImpl(
    private val signatures: MutableList<Long>,
    private val namespace: Short
) : FaultRegistrar,
    UnsafeCloseableScope() {

    override fun <Model : Any, Transfer : Any> create(
        name: String,
        signature: Long,
        adapter: ExportAdapter<Transfer, Model>,
        handler: FaultHandler<Model>
    ): Catchable<Model, Transfer> = notClosed {
        val identifier = signatures.size.toShortChecking()
        signatures.add(signature)

        Catchable(
            name = name,
            namespace = namespace,
            identifier = identifier,
            adapter = adapter,
            handler = handler
        )
    }
}