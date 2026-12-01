package remex.client.fault

import remex.adapter.ExportDescriptor
import remex.adapter.InOutAdapter
import remex.client.toShortChecking
import remex.utils.closeable.CloseableScope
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

    override fun <Model : Any, Export : Any> register(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        adapter: InOutAdapter<Model, Export>,
        reconstructor: FaultReconstructor<Model>,
        match: (throwable: Throwable) -> Model?
    ): ConcreteCatchable<Model, Export> = add { identifier ->
        CatchableImpl.Concrete(
            name = name,
            signature = signature,
            namespace = namespace,
            identifier = identifier,
            model = model,
            parent = parent,
            adapter = adapter,
            reconstructor = reconstructor,
            matcher = match
        )
    }

    override fun <Model : Any, Export : Any> registerAbstract(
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
