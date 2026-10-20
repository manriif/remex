package shuttle.client.dsl.flow

import shuttle.adapter.ExportAdapter
import shuttle.client.fault.FaultHandler
import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty

public class Catchable<Model, Transfer> internal constructor(
    internal val name: String,
    internal val namespace: Short,
    internal val identifier: Short,
    internal val adapter: ExportAdapter<Transfer, Model>,
    internal val handler: FaultHandler<Model>
) {

    public typealias Property<Model, Transfer> =
            ReadOnlyProperty<Any?, Catchable<Model, Transfer>>

    public typealias Provider<Model, Transfer> =
            PropertyDelegateProvider<Any?, Property<Model, Transfer>>
}