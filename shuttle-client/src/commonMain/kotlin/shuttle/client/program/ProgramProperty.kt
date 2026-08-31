package shuttle.client.program

import shuttle.client.compiler.NamedSymbol
import shuttle.client.compiler.references.Reference.Root
import shuttle.client.export.ExportMapper
import shuttle.client.function.FunctionContainer
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.Invoker
import kotlin.reflect.KProperty

internal class ProgramProperty<Functions : FunctionContainer, Imports, Exports, Output>(
    idGenerator: ProgramIdentifierGenerator,
    invoker: Invoker,
    functions: Functions,
    mapper: ExportMapper<Exports, Output>,
    build: ProgramBuilder<Functions, Imports>.(Root<Imports>) -> Exports
) : Invocable.Property<Imports, Output> {

    private val instance = NamedSymbol { name ->
        InvocableImpl.OfProgram(
            invoker = invoker,
            idGenerator = idGenerator,
            name = name,
            functions = functions,
            mapper = mapper,
            build = build
        )
    }

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Invocable<Imports, Output> = instance.getOrCreate(property)
}