package shuttle.client.function

import shuttle.adapter.Descriptor
import shuttle.adapter.ExportAdapter
import shuttle.adapter.ImportAdapter
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.adapter.ReferenceImporter
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableFunction
import shuttle.client.invocable.Invoker
import shuttle.client.adapter.UnitReferenceAdapter
import shuttle.client.service.FunctionSignature
import shuttle.internal.toShortChecking
import shuttle.utils.closeable.CloseableScope

internal class ClientFunctionRegistrarImpl(
    private val invoker: Invoker,
    private val signatures: MutableList<FunctionSignature>,
    private val namespace: Short,
    private val scope: CloseableScope
) : ClientFunctionRegistrar {

    // The identifier of the function, its position among those of the service.
    private fun register(
        receiver: String?,
        name: String,
        signature: Long
    ): Short = scope.notClosed({ "Registrar is closed" }) {
        val identifier = signatures.size.toShortChecking()
        signatures.add(FunctionSignature(receiver, name, signature))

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

    override fun <Input, Import : Any, Export : Any, Output> create(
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

    override fun <Export : Any, Output> create(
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

    override fun <Input, Import : Any> create(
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

    override fun create(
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

    override fun createGeneric(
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
            exportAdapter = exportAdapter
        )

        override fun <Input, Import : Any, Export : Any, Output> invocable(
            importAdapter: ImportAdapter<Input, Import>,
            descriptor: Descriptor<Import>,
            exportAdapter: ExportAdapter<Export, Output>
        ): Invocable<Input, Import, Export, Output> =
            invocable(FunctionReferenceImportAdapter(importAdapter), descriptor, exportAdapter)

        override fun <Export : Any, Output> invocable(
            exportAdapter: ExportAdapter<Export, Output>
        ): Invocable<Unit, Unit, Export, Output> =
            invocable(UnitReferenceAdapter, UnitReferenceAdapter, exportAdapter)

        override fun <Input, Import : Any> invocable(
            importAdapter: ImportAdapter<Input, Import>,
            descriptor: Descriptor<Import>
        ): Invocable<Input, Import, Unit, Unit> = invocable(
            FunctionReferenceImportAdapter(importAdapter),
            descriptor,
            UnitReferenceAdapter
        )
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