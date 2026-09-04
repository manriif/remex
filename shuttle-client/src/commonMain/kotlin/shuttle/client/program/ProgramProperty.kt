package shuttle.client.program

import shuttle.client.named.LazyNamedInstance
import shuttle.client.exports.Exporter
import shuttle.client.imports.Importer
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.Invoker
import shuttle.client.proxy.ProxyApi
import kotlin.reflect.KProperty

internal class ProgramProperty<Api : ProxyApi, Input, Import, Export, Output>(
    idGenerator: ProgramIdentifierGenerator,
    invoker: Invoker,
    api: Api,
    importer: Importer<Input, Import>,
    exporter: Exporter<Export, Output>,
    build: ProgramBuilder<Api>.(Import) -> Export
) : Invocable.Property<Input, Output> {

    private val instance = LazyNamedInstance { name ->
        InvocableImpl.OfProgram(
            invoker = invoker,
            idGenerator = idGenerator,
            name = name,
            api = api,
            importer = importer,
            exporter = exporter,
            build = build
        )
    }

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Invocable<Input, Output> = instance.getOrCreate(property)
}