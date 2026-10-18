package shuttle.client.function

import shuttle.adapters.ImportAdapter
import shuttle.client.adapter.ReferenceExportAdapter
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.adapter.ReferenceImporter
import shuttle.client.adapter.UnitReferenceExportAdapter
import shuttle.client.adapter.UnitReferenceImportAdapter
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableFunction
import shuttle.client.invocable.Invoker
import shuttle.client.invocable.invocableProvider
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.closeable.UnsafeCloseableScope

internal class FunctionFactoryImpl(
    private val idGenerator: ProgramIdentifierGenerator,
    private val invoker: Invoker
) : FunctionFactory,
    UnsafeCloseableScope() {

    private fun <Input : Any, Import : Any, Export : Any, Output : Any> createProvider(
        namespace: Short,
        identifier: Short,
        importAdapter: ReferenceImportAdapter<Input, Import>,
        exportAdapter: ReferenceExportAdapter<Export, Output>
    ): Invocable.Provider<Input, Import, Export, Output> = notClosed {
        invocableProvider { name ->
            InvocableFunction(
                invoker = invoker,
                idGenerator = idGenerator,
                name = name,
                namespace = namespace,
                identifier = identifier,
                importAdapter = importAdapter,
                exportAdapter = exportAdapter
            )
        }
    }

    override fun <Input : Any, Import : Any, Export : Any, Output : Any> creating(
        namespace: Short,
        identifier: Short,
        importAdapter: ImportAdapter<Input, Import>,
        exportAdapter: ReferenceExportAdapter<Export, Output>
    ): Invocable.Provider<Input, Import, Export, Output> = createProvider(
        namespace = namespace,
        identifier = identifier,
        importAdapter = FunctionReferenceImportAdapter(importAdapter),
        exportAdapter = exportAdapter
    )

    override fun <Export : Any, Output : Any> creating(
        namespace: Short,
        identifier: Short,
        exportAdapter: ReferenceExportAdapter<Export, Output>
    ): Invocable.Provider<Unit, Unit, Export, Output> = createProvider(
        namespace = namespace,
        identifier = identifier,
        importAdapter = UnitReferenceImportAdapter,
        exportAdapter = exportAdapter
    )

    override fun <Input : Any, Import : Any> creating(
        namespace: Short,
        identifier: Short,
        importAdapter: ImportAdapter<Input, Import>
    ): Invocable.Provider<Input, Import, Unit, Unit> = createProvider(
        namespace = namespace,
        identifier = identifier,
        importAdapter = FunctionReferenceImportAdapter(importAdapter),
        exportAdapter = UnitReferenceExportAdapter
    )

    override fun creating(
        namespace: Short,
        identifier: Short
    ): Invocable.Provider<Unit, Unit, Unit, Unit> = createProvider(
        namespace = namespace,
        identifier = identifier,
        importAdapter = UnitReferenceImportAdapter,
        exportAdapter = UnitReferenceExportAdapter
    )

    ///////////////////////////////////////////////////////////////////////////
    // Adapters
    ///////////////////////////////////////////////////////////////////////////

    private class FunctionReferenceImportAdapter<Input, Import>(
        private val adapter: ImportAdapter<Input, Import>
    ): ReferenceImportAdapter<Input, Import> {

        override fun ReferenceImporter<Input>.create(): Import = adapter.run { create() }
    }
}