package shuttle.client.program

import shuttle.client.helpers.LazyPropertyInitializer
import shuttle.client.exports.ExportMapper
import shuttle.client.imports.ImportMapper
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.Invoker
import shuttle.client.proxy.ProxyApi
import kotlin.reflect.KProperty

internal class ProgramProperty<Api : ProxyApi, Input, Import, Export, Output>(
    idGenerator: ProgramIdentifierGenerator,
    invoker: Invoker,
    api: Api,
    importMapper: ImportMapper<Input, Import>,
    exportMapper: ExportMapper<Export, Output>,
    build: ProgramBuilder<Api>.(Import) -> Export
) : Invocable.Property<Input, Output> {

    private val instance = LazyPropertyInitializer { name ->
        InvocableImpl.Program(
            invoker = invoker,
            idGenerator = idGenerator,
            name = name,
            api = api,
            importMapper = importMapper,
            exportMapper = exportMapper,
            build = build
        )
    }

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Invocable<Input, Output> = instance.getOrCreate(property)
}