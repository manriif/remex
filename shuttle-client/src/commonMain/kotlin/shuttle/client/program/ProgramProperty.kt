package shuttle.client.program

import shuttle.client.internal.LazyPropertyInitializer
import shuttle.client.adapter.ExportAdapter
import shuttle.client.adapter.ImportAdapter
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.Invoker
import shuttle.client.invocable.InvocableProgram
import shuttle.client.proxy.ProxyApi
import kotlin.reflect.KProperty

internal class ProgramProperty<Api : ProxyApi, Input, Import, Export: Any, Output>(
    idGenerator: ProgramIdentifierGenerator,
    invoker: Invoker,
    api: Api,
    importAdapter: ImportAdapter<Input, Import>,
    exportAdapter: ExportAdapter<Export, Output>,
    build: ProgramBuilder<Export, Api>.(Import) -> Nothing
) : Invocable.Property<Input, Import, Export, Output> {

    private val instance = LazyPropertyInitializer { name ->
        InvocableProgram(
            invoker = invoker,
            idGenerator = idGenerator,
            name = name,
            api = api,
            importAdapter = importAdapter,
            exportAdapter = exportAdapter,
            build = build
        )
    }

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Invocable<Input, Import, Export, Output> = instance.getOrCreate(property)
}