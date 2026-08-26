package shuttle.client.function

import shuttle.client.external.ExportDescriptor
import shuttle.client.external.ImportDescriptor
import shuttle.client.helpers.NamedInstance
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.Invoker
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.instruction.FunctionScope
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty

internal class FunctionProperty<Imports : Any, Exports : Any>(
    idGenerator: ProgramIdentifierGenerator,
    invoker: Invoker,
    scope: FunctionScope,
    identifier: Short,
    importDescriptor: ImportDescriptor<Imports>,
    exportDescriptor: ExportDescriptor<Exports>,
    exportFactory: () -> Exports
) : ReadOnlyProperty<FunctionContainer, Invocable<Imports, Exports>> {

    private val instance = NamedInstance { name ->
        InvocableImpl.OfFunction(
            idGenerator = idGenerator,
            invoker = invoker,
            name = name,
            scope = scope,
            identifier = identifier,
            importDescriptor = importDescriptor,
            exportDescriptor = exportDescriptor,
            exportFactory = exportFactory
        )
    }

    override fun getValue(
        thisRef: FunctionContainer,
        property: KProperty<*>
    ): Invocable<Imports, Exports> = instance.getOrCreate(property)
}