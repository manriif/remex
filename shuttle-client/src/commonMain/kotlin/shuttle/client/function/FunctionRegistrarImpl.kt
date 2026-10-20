package shuttle.client.function

import shuttle.adapter.Descriptor
import shuttle.adapter.ExportAdapter
import shuttle.adapter.ImportAdapter
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.adapter.ReferenceImporter
import shuttle.client.adapter.UnitDescriptor
import shuttle.client.adapter.UnitExportAdapter
import shuttle.client.adapter.UnitReferenceImportAdapter
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableFunction
import shuttle.client.invocable.Invoker
import shuttle.client.invocable.invocableProvider
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.closeable.UnsafeCloseableScope
import shuttle.toShortChecking

internal class FunctionRegistrarImpl(
    private val idGenerator: ProgramIdentifierGenerator,
    private val invoker: Invoker,
    private val signatures: MutableList<Long>,
    private val namespace: Short
) : FunctionRegistrar,
    UnsafeCloseableScope() {

    private fun <Input : Any, Import : Any, Export : Any, Output : Any> createProvider(
        signature: Long,
        importAdapter: ReferenceImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>,
        exportAdapter: ExportAdapter<Export, Output>
    ): Invocable.Provider<Input, Import, Export, Output> = notClosed {
        val identifier = signatures.size.toShortChecking()
        signatures.add(signature)

        invocableProvider { name ->
            InvocableFunction(
                invoker = invoker,
                idGenerator = idGenerator,
                name = name,
                namespace = namespace,
                identifier = identifier,
                importAdapter = importAdapter,
                descriptor = descriptor,
                exportAdapter = exportAdapter
            )
        }
    }

    override fun <Input : Any, Import : Any, Export : Any, Output : Any> creating(
        signature: Long,
        importAdapter: ImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>,
        exportAdapter: ExportAdapter<Export, Output>
    ): Invocable.Provider<Input, Import, Export, Output> = createProvider(
        signature = signature,
        importAdapter = FunctionReferenceImportAdapter(importAdapter),
        descriptor = descriptor,
        exportAdapter = exportAdapter
    )

    override fun <Export : Any, Output : Any> creating(
        signature: Long,
        exportAdapter: ExportAdapter<Export, Output>
    ): Invocable.Provider<Unit, Unit, Export, Output> = createProvider(
        signature = signature,
        importAdapter = UnitReferenceImportAdapter,
        descriptor = UnitDescriptor,
        exportAdapter = exportAdapter
    )

    override fun <Input : Any, Import : Any> creating(
        signature: Long,
        importAdapter: ImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>
    ): Invocable.Provider<Input, Import, Unit, Unit> = createProvider(
        signature = signature,
        importAdapter = FunctionReferenceImportAdapter(importAdapter),
        descriptor = descriptor,
        exportAdapter = UnitExportAdapter
    )

    override fun creating(
        signature: Long
    ): Invocable.Provider<Unit, Unit, Unit, Unit> = createProvider(
        signature = signature,
        importAdapter = UnitReferenceImportAdapter,
        descriptor = UnitDescriptor,
        exportAdapter = UnitExportAdapter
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