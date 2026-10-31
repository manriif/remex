package shuttle.client.fault

import shuttle.adapter.ExportAdapter
import shuttle.adapter.ExportDescriptor
import shuttle.utils.closeable.CloseableScope
import shuttle.toShortChecking
import kotlin.reflect.KClass

internal class ClientFaultRegistrarImpl(
    private val faults: MutableList<CatchableImpl<*, *>>,
    private val namespace: Short,
    private val scope: CloseableScope
) : ClientFaultRegistrar {

    private fun <T : CatchableImpl<*, *>> add(
        create: (identifier: Short) -> T
    ): T = scope.notClosed({ "Registrar is closed" }) {
        val fault = create(faults.size.toShortChecking())
        faults.add(fault)
        fault
    }

    override fun <Model : Any, Export : Any> create(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        exportAdapter: ExportAdapter<Export, Model>,
        reconstructor: FaultReconstructor<Model>
    ): ConcreteCatchable<Model, Export> = add { identifier ->
        CatchableImpl.Concrete(
            name = name,
            signature = signature,
            namespace = namespace,
            identifier = identifier,
            model = model,
            parent = parent,
            exportAdapter = exportAdapter,
            reconstructor = reconstructor
        )
    }

    override fun <Model : Any, Export : Any> createAbstract(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        exportDescriptor: ExportDescriptor<Export>
    ): Catchable<Model, Export> = add { identifier ->
        CatchableImpl.Abstract(
            name = name,
            signature = signature,
            namespace = namespace,
            identifier = identifier,
            model = model,
            parent = parent,
            exportDescriptor = exportDescriptor
        )
    }
}
