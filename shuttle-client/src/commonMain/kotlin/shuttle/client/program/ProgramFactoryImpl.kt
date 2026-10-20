package shuttle.client.program

import shuttle.adapter.ExportAdapter
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.adapter.UnitExportAdapter
import shuttle.client.adapter.UnitReferenceImportAdapter
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableProgram
import shuttle.client.invocable.Invoker
import shuttle.closeable.CloseableScope
import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty

internal class ProgramFactoryImpl<Environment>(
    private val idGenerator: ProgramIdentifierGenerator,
    private val invoker: Invoker,
    private val environment: Environment,
    private val scope: CloseableScope
) : ProgramFactory<Environment> {

    override fun <
            Input : Any,
            Import : Any,
            Export : Any,
            Output : Any> creating(
        importAdapter: ReferenceImportAdapter<Input, Import>,
        exportAdapter: ExportAdapter<Export, Output>,
        build: ProgramBuilder<Export, Environment>.(Import) -> Nothing
    ): Invocable.Provider<Input, Import, Export, Output> =
        scope.notClosed({ "Factory is closed" }) {
            PropertyDelegateProvider { _, property ->
                val program = InvocableProgram(
                    invoker = invoker,
                    idGenerator = idGenerator,
                    name = property.name,
                    environment = environment,
                    importAdapter = importAdapter,
                    exportAdapter = exportAdapter,
                    build = build
                )

                ReadOnlyProperty { _, _ -> program }
            }
        }

    override fun <Export : Any, Output : Any> creating(
        exportAdapter: ExportAdapter<Export, Output>,
        build: ProgramBuilder<Export, Environment>.() -> Nothing
    ): Invocable.Provider<Unit, Unit, Export, Output> = creating(
        importAdapter = UnitReferenceImportAdapter,
        exportAdapter = exportAdapter,
        build = { build() }
    )

    override fun <Input : Any, Import : Any> creating(
        importAdapter: ReferenceImportAdapter<Input, Import>,
        build: ProgramBuilder<Unit, Environment>.(Import) -> Unit
    ): Invocable.Provider<Input, Import, Unit, Unit> = creating(
        importAdapter = importAdapter,
        exportAdapter = UnitExportAdapter,
        build = { import ->
            build(import)
            Return(Unit)
        }
    )

    override fun creating(
        build: ProgramBuilder<Unit, Environment>.() -> Unit
    ): Invocable.Provider<Unit, Unit, Unit, Unit> = creating(
        importAdapter = UnitReferenceImportAdapter,
        exportAdapter = UnitExportAdapter,
        build = {
            build()
            Return(Unit)
        }
    )
}