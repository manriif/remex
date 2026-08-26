package shuttle.client.program

import shuttle.client.helpers.NamedInstance
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.Invoker
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty

internal class ProgramProperty<Functions, Imports : Any, Exports : Any>(
    idGenerator: ProgramIdentifierGenerator,
    invoker: Invoker,
    functions: Functions,
    exportFactory: () -> Exports,
    build: ProgramBuilder<Functions, Imports, Exports>.() -> Unit
) : ReadOnlyProperty<Any?, Invocable<Imports, Exports>> {

    private val instance = NamedInstance { name ->
        InvocableImpl.OfProgram(
            invoker = invoker,
            program = compileProgram(
                identifier = idGenerator.generate(),
                name = name,
                exportFactory = exportFactory
            ) {
                ProgramBuilderImpl(this, functions).use(build)
            }
        )
    }

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Invocable<Imports, Exports> = instance.getOrCreate(property)
}