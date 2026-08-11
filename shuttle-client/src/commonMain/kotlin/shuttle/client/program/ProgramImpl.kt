package shuttle.client.program

import shuttle.client.invocable.InvocableContext
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.Invoker
import shuttle.client.invocable.createInvocableContext
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty

/**
 * Actual [Program] implementation.
 */
internal class ProgramImpl<Imports : Any, Exports : Any>(
    invoker: Invoker,
    override val context: InvocableContext<Imports, Exports>
) : Program<Imports, Exports>,
    InvocableImpl<Imports, Exports>(invoker)

///////////////////////////////////////////////////////////////////////////
// Property
///////////////////////////////////////////////////////////////////////////

internal class ProgramProperty<Functions, Imports : Any, Exports : Any>(
    identifier: Short,
    invoker: Invoker,
    functions: Functions,
    exportFactory: () -> Exports,
    build: ProgramBuilder<Functions, Imports, Exports>.() -> Unit
) : ReadOnlyProperty<Any?, Program<Imports, Exports>> {

    private var holder: Holder<Functions, Imports, Exports>? =
        Holder(identifier, invoker, functions, exportFactory, build)

    private var instance: Program<Imports, Exports>? = null

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Program<Imports, Exports> = instance ?: run {
        checkNotNull(holder).create(property.name).also { program ->
            holder = null
            instance = program
        }
    }

    private class Holder<Functions, Imports : Any, Exports : Any>(
        private val identifier: Short,
        private val invoker: Invoker,
        private val functions: Functions,
        private val exportFactory: () -> Exports,
        private val build: ProgramBuilder<Functions, Imports, Exports>.() -> Unit
    ) {

        fun create(name: String): Program<Imports, Exports> = ProgramImpl(
            invoker = invoker,
            context = createInvocableContext(
                identifier = identifier,
                name = name,
                exportFactory = exportFactory
            ) {
                ProgramBuilderImpl(this, functions).use(build)
            }
        )
    }
}