package remex.client.function

import remex.adapter.Descriptor
import remex.adapter.ExportAdapter
import remex.adapter.ImportAdapter
import remex.adapter.InOutAdapter
import remex.client.adapter.NullableForm
import remex.client.adapter.ReferenceImportAdapter
import remex.client.adapter.ReferenceImporter
import remex.client.adapter.UnitReferenceAdapter
import remex.client.adapter.leafCount
import remex.client.adapter.nullableFormOf
import remex.client.invocable.Invocable
import remex.client.invocable.InvocableFunction
import remex.client.invocable.Invoker
import remex.client.service.RegisteredFunction
import remex.client.toShortChecking
import remex.utils.closeable.CloseableScope

internal class ClientFunctionRegistrarImpl(
    private val invoker: Invoker,
    private val functions: MutableList<RegisteredFunction>,
    private val namespace: Short,
    private val scope: CloseableScope
) : ClientFunctionRegistrar {

    // The identifier of the function, its position among those of the service.
    private fun register(
        receiver: String?,
        name: String,
        signature: Long
    ): Short = scope.notClosed({ "Registrar is closed" }) {
        val identifier = functions.size.toShortChecking()
        functions.add(RegisteredFunction(receiver, name, signature))

        identifier
    }

    private fun <Input, Import : Any, Export : Any, Output> createInvocable(
        receiver: String?,
        name: String,
        signature: Long,
        suspend: Boolean,
        importAdapter: ReferenceImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>,
        exportAdapter: ExportAdapter<Export, Output>
    ): Invocable<Input, Import, Export, Output> = InvocableFunction(
        invoker = invoker,
        name = name,
        namespace = namespace,
        identifier = register(receiver, name, signature),
        suspend = suspend,
        importAdapter = importAdapter,
        descriptor = descriptor,
        exportAdapter = exportAdapter
    )

    override fun <Input, Import : Any, Export : Any, Output> register(
        receiver: String?,
        name: String,
        signature: Long,
        suspend: Boolean,
        importAdapter: ImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>,
        exportAdapter: ExportAdapter<Export, Output>
    ): Invocable<Input, Import, Export, Output> = createInvocable(
        receiver = receiver,
        name = name,
        signature = signature,
        suspend = suspend,
        importAdapter = FunctionReferenceImportAdapter(importAdapter),
        descriptor = descriptor,
        exportAdapter = exportAdapter
    )

    override fun <Export : Any, Output> register(
        receiver: String?,
        name: String,
        signature: Long,
        suspend: Boolean,
        exportAdapter: ExportAdapter<Export, Output>
    ): Invocable<Unit, Unit, Export, Output> = createInvocable(
        receiver = receiver,
        name = name,
        signature = signature,
        suspend = suspend,
        importAdapter = UnitReferenceAdapter,
        descriptor = UnitReferenceAdapter,
        exportAdapter = exportAdapter
    )

    override fun <Input, Import : Any> register(
        receiver: String?,
        name: String,
        signature: Long,
        suspend: Boolean,
        importAdapter: ImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>
    ): Invocable<Input, Import, Unit, Unit> = createInvocable(
        receiver = receiver,
        name = name,
        signature = signature,
        suspend = suspend,
        importAdapter = FunctionReferenceImportAdapter(importAdapter),
        descriptor = descriptor,
        exportAdapter = UnitReferenceAdapter
    )

    override fun register(
        receiver: String?,
        name: String,
        signature: Long,
        suspend: Boolean
    ): Invocable<Unit, Unit, Unit, Unit> = createInvocable(
        receiver = receiver,
        name = name,
        signature = signature,
        suspend = suspend,
        importAdapter = UnitReferenceAdapter,
        descriptor = UnitReferenceAdapter,
        exportAdapter = UnitReferenceAdapter
    )

    override fun registerGeneric(
        receiver: String?,
        name: String,
        signature: Long,
        suspend: Boolean
    ): GenericFunction = GenericFunctionImpl(name, register(receiver, name, signature), suspend)

    // The invocables of each call share the identifier of the function.
    private inner class GenericFunctionImpl(
        private val name: String,
        private val identifier: Short,
        private val suspend: Boolean
    ) : GenericFunction {

        private fun <Input, Import : Any, Export : Any, Output> invocable(
            typeArguments: List<InOutAdapter<*, *>>,
            importAdapter: ReferenceImportAdapter<Input, Import>,
            descriptor: Descriptor<Import>,
            exportAdapter: ExportAdapter<Export, Output>
        ): Invocable<Input, Import, Export, Output> = InvocableFunction(
            invoker = invoker,
            name = name,
            namespace = namespace,
            identifier = identifier,
            suspend = suspend,
            importAdapter = importAdapter,
            descriptor = descriptor,
            exportAdapter = exportAdapter,
            shapes = typeArguments.map(::shapeOf)
        )

        override fun <Input, Import : Any, Export : Any, Output> invocable(
            typeArguments: List<InOutAdapter<*, *>>,
            importAdapter: ImportAdapter<Input, Import>,
            descriptor: Descriptor<Import>,
            exportAdapter: ExportAdapter<Export, Output>
        ): Invocable<Input, Import, Export, Output> = invocable(
            typeArguments,
            FunctionReferenceImportAdapter(importAdapter),
            descriptor,
            exportAdapter
        )

        override fun <Export : Any, Output> invocable(
            typeArguments: List<InOutAdapter<*, *>>,
            exportAdapter: ExportAdapter<Export, Output>
        ): Invocable<Unit, Unit, Export, Output> =
            invocable(typeArguments, UnitReferenceAdapter, UnitReferenceAdapter, exportAdapter)

        override fun <Input, Import : Any> invocable(
            typeArguments: List<InOutAdapter<*, *>>,
            importAdapter: ImportAdapter<Input, Import>,
            descriptor: Descriptor<Import>
        ): Invocable<Input, Import, Unit, Unit> = invocable(
            typeArguments,
            FunctionReferenceImportAdapter(importAdapter),
            descriptor,
            UnitReferenceAdapter
        )

        override fun invocable(
            typeArguments: List<InOutAdapter<*, *>>
        ): Invocable<Unit, Unit, Unit, Unit> = invocable(
            typeArguments,
            UnitReferenceAdapter,
            UnitReferenceAdapter,
            UnitReferenceAdapter
        )
    }

    // How a value of the type argument crosses, which the server reads it by: the number of its
    // leaves, negative for an argument that takes the null itself.
    private fun shapeOf(adapter: InOutAdapter<*, *>): Int {
        val leaves = adapter.leafCount()
        return if (nullableFormOf(adapter) == NullableForm.Presence) leaves else -leaves
    }

    ///////////////////////////////////////////////////////////////////////////
    // Adapters
    ///////////////////////////////////////////////////////////////////////////

    private class FunctionReferenceImportAdapter<Input, Import>(
        private val adapter: ImportAdapter<Input, Import>
    ) : ReferenceImportAdapter<Input, Import> {

        override fun ReferenceImporter<Input>.create(): Import = adapter.run { create() }
    }
}