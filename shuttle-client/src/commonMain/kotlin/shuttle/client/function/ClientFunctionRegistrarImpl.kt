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
import shuttle.toShortChecking
import shuttle.utils.closeable.CloseableScope

internal class ClientFunctionRegistrarImpl(
    private val invoker: Invoker,
    private val signatures: MutableList<FunctionSignature>,
    private val namespace: Short,
    private val scope: CloseableScope
) : ClientFunctionRegistrar {

    private fun <Input, Import : Any, Export : Any, Output> createInvocable(
        receiver: String?,
        name: String,
        signature: Long,
        suspend: Boolean,
        importAdapter: ReferenceImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>,
        exportAdapter: ExportAdapter<Export, Output>
    ): Invocable<Input, Import, Export, Output> = scope.notClosed({ "Registrar is closed" }) {
        val identifier = signatures.size.toShortChecking()
        signatures.add(FunctionSignature(receiver, name, signature))

        InvocableFunction(
            invoker = invoker,
            name = name,
            namespace = namespace,
            identifier = identifier,
            suspend = suspend,
            importAdapter = importAdapter,
            descriptor = descriptor,
            exportAdapter = exportAdapter
        )
    }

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

    ///////////////////////////////////////////////////////////////////////////
    // Adapters
    ///////////////////////////////////////////////////////////////////////////

    private class FunctionReferenceImportAdapter<Input, Import>(
        private val adapter: ImportAdapter<Input, Import>
    ) : ReferenceImportAdapter<Input, Import> {

        override fun ReferenceImporter<Input>.create(): Import = adapter.run { create() }
    }
}