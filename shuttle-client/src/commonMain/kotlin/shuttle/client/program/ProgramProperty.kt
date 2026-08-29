package shuttle.client.program

import shuttle.client.compiler.references.Reference
import shuttle.client.external.Instantiator
import shuttle.client.function.FunctionContainer
import shuttle.client.helpers.NamedInstance
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.Invoker
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty

internal class ProgramProperty<Functions : FunctionContainer, Imports, Exports>(
    idGenerator: ProgramIdentifierGenerator,
    invoker: Invoker,
    functions: Functions,
    build: ProgramBuilder.Exporting<Functions, Imports, Exports>.(
        imports: Reference.Root<Imports>
    ) -> ProgramExport<Exports>
) : ReadOnlyProperty<Any?, Invocable<Imports, Exports>> {

    private val instance = NamedInstance { name ->
        InvocableImpl.OfProgram(
            invoker = invoker,
            idGenerator = idGenerator,
            name = name,
            functions = functions,
            build = build
        )
    }

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Invocable<Imports, Exports> = instance.getOrCreate(property)
}