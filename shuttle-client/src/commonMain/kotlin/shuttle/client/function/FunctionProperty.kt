package shuttle.client.function

import shuttle.client.compiler.NamedSymbol
import shuttle.client.export.ExportMapper
import shuttle.client.export.Exporter
import shuttle.client.import.Importer
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.Invoker
import shuttle.client.program.ProgramIdentifierGenerator
import kotlin.reflect.KProperty

internal class FunctionProperty<Imports, Exports, Output>(
    idGenerator: ProgramIdentifierGenerator,
    invoker: Invoker,
    identifier: Short,
    importer: Importer<Imports>,
    exporter: Exporter<Exports>,
    mapper: ExportMapper<Exports, Output>
) : Invocable.Property<Imports, Output> {

    private val instance = NamedSymbol { name ->
        InvocableImpl.OfFunction(
            invoker = invoker,
            idGenerator = idGenerator,
            name = name,
            identifier = identifier,
            importer = importer,
            exporter = exporter,
            mapper = mapper
        )
    }

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Invocable<Imports, Output> = instance.getOrCreate(property)
}