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
internal class ProgramImpl<Imports : Any, Inputs : Any, Outputs : Any, Exports : Any>(
    invoker: Invoker,
    override val context: InvocableContext<Imports, Inputs, Outputs, Exports>
) : Program<Imports, Inputs, Outputs, Exports>,
    InvocableImpl<Imports, Inputs, Outputs, Exports>(invoker)

///////////////////////////////////////////////////////////////////////////
// Property
///////////////////////////////////////////////////////////////////////////

internal class ProgramProperty<Functions, Imports : Any, Inputs : Any, Outputs : Any, Exports : Any>(
    identifier: Short,
    invoker: Invoker,
    functions: Functions,
    importMapper: ProgramImportMapper<Imports, Inputs>,
    exportMapper: ProgramExportMapper<Exports, Outputs>,
    exportFactory: () -> Exports,
    build: ProgramBuilder<Functions, Imports, Inputs, Outputs, Exports>.() -> Unit
) : ReadOnlyProperty<Any?, Program<Imports, Inputs, Outputs, Exports>> {

    private var holder: Holder<Functions, Imports, Inputs, Outputs, Exports>? =
        Holder(identifier, invoker, functions, importMapper, exportMapper, exportFactory, build)

    private var instance: Program<Imports, Inputs, Outputs, Exports>? = null

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Program<Imports, Inputs, Outputs, Exports> = instance ?: run {
        checkNotNull(holder).create(property.name).also { program ->
            holder = null
            instance = program
        }
    }

    private class Holder<Functions, Imports : Any, Inputs : Any, Outputs : Any, Exports : Any>(
        private val identifier: Short,
        private val invoker: Invoker,
        private val functions: Functions,
        private val importMapper: ProgramImportMapper<Imports, Inputs>,
        private val exportMapper: ProgramExportMapper<Exports, Outputs>,
        private val exportFactory: () -> Exports,
        private val build: ProgramBuilder<Functions, Imports, Inputs, Outputs, Exports>.() -> Unit
    ) {

        fun create(name: String): Program<Imports, Inputs, Outputs, Exports> = ProgramImpl(
            invoker = invoker,
            context = createInvocableContext(
                identifier = identifier,
                name = name,
                importMapper = importMapper,
                exportMapper = exportMapper,
                exportFactory = exportFactory
            ) { input, output, _, _ ->
                ProgramBuilderImpl(this, functions, input, output).use(build)
            }
        )
    }
}