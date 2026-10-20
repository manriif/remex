package shuttle.client.fault

import shuttle.adapter.ExportAdapter
import shuttle.client.dsl.flow.Catchable
import shuttle.closeable.UnsafeCloseableScope
import shuttle.getAndIncrementChecking
import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty

internal class FaultRegistrarImpl(private val namespace: Short) :
    FaultRegistrar,
    UnsafeCloseableScope() {

    private var nextFaultId: Short = 0

    override fun <Model : Any, Transfer : Any> create(
        adapter: ExportAdapter<Transfer, Model>,
        handler: FaultHandler<Model>
    ): Catchable.Provider<Model, Transfer> = notClosed {
        val identifier = getAndIncrementChecking(::nextFaultId) {
            "Reached the maximum number of catchables"
        }

        PropertyDelegateProvider { _, property ->
            val catchable = Catchable(
                name = property.name,
                namespace = namespace,
                identifier = identifier,
                adapter = adapter,
                handler = handler
            )

            ReadOnlyProperty { _, _ -> catchable }
        }
    }
}