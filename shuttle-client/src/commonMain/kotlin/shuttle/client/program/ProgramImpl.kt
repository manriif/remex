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
internal class ProgramImpl<Import : Any, Input : Any, Output : Any, Export : Any>(
    invoker: Invoker,
    override val context: InvocableContext<Import, Input, Output, Export>
) : Program<Import, Input, Output, Export>,
    InvocableImpl<Import, Input, Output, Export>(invoker)

///////////////////////////////////////////////////////////////////////////
// Property
///////////////////////////////////////////////////////////////////////////

internal class ProgramProperty<Functions, Import : Any, Input : Any, Output : Any, Export : Any>(
    identifier: Short,
    invoker: Invoker,
    functions: Functions,
    importMapper: ProgramImportMapper<Import, Input>,
    exportMapper: ProgramExportMapper<Export, Output>,
    exportFactory: () -> Export,
    build: ProgramBuilder<Functions, Import, Input, Output, Export>.() -> Unit
) : ReadOnlyProperty<Any?, Program<Import, Input, Output, Export>> {

    private var holder: Holder<Functions, Import, Input, Output, Export>? =
        Holder(identifier, invoker, functions, importMapper, exportMapper, exportFactory, build)

    private var instance: Program<Import, Input, Output, Export>? = null

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Program<Import, Input, Output, Export> = instance ?: run {
        checkNotNull(holder).create(property.name).also { program ->
            holder = null
            instance = program
        }
    }

    private class Holder<Functions, Import : Any, Input : Any, Output : Any, Export : Any>(
        private val identifier: Short,
        private val invoker: Invoker,
        private val functions: Functions,
        private val importMapper: ProgramImportMapper<Import, Input>,
        private val exportMapper: ProgramExportMapper<Export, Output>,
        private val exportFactory: () -> Export,
        private val build: ProgramBuilder<Functions, Import, Input, Output, Export>.() -> Unit
    ) {

        fun create(name: String): Program<Import, Input, Output, Export> = ProgramImpl(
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