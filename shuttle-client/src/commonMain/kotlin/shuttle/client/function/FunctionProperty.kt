package shuttle.client.function

import shuttle.client.compiler.NamedSymbol
import shuttle.client.export.Export
import shuttle.client.export.Exporter
import shuttle.client.import.Import
import shuttle.client.import.Importer
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.Invoker
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.function.FunctionMetadata
import kotlin.reflect.KProperty

internal class FunctionProperty<Input: Any, Output: Any>(
    idGenerator: ProgramIdentifierGenerator,
    invoker: Invoker,
    identifier: Short,
    importer: FunctionImporter<Input>,
    exporter: FunctionExporter<Output>
) : Invocable.Property<Input, Output> {

    private val instance = NamedSymbol { name ->
        InvocableImpl.OfFunction(
            invoker = invoker,
            idGenerator = idGenerator,
            name = name,
            identifier = identifier,
            importer = importer,
            exporter = exporter
        )
    }

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Invocable<Input, Output> = instance.getOrCreate(property)
}