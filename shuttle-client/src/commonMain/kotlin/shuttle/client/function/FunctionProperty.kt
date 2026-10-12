package shuttle.client.function

import shuttle.client.adapter.ExportAdapter
import shuttle.client.internal.LazyPropertyInitializer
import shuttle.client.adapter.ImportAdapter
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableFunction
import shuttle.client.invocable.Invoker
import shuttle.client.program.ProgramIdentifierGenerator
import kotlin.reflect.KProperty

internal class FunctionProperty<Input : Any, Import : Any, Export : Any, Output : Any>(
    idGenerator: ProgramIdentifierGenerator,
    invoker: Invoker,
    namespace: Short,
    identifier: Short,
    importAdapter: ImportAdapter<Input, Import>,
    exportAdapter: ExportAdapter<Export, Output>,
) : Invocable.Property<Input, Import, Export, Output> {

    private val instance = LazyPropertyInitializer { name ->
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

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Invocable<Input, Import, Export, Output> = instance.getOrCreate(property)
}