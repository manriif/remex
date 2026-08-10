package shuttle.client.function

import shuttle.client.invocable.InvocableContext
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.Invoker
import shuttle.client.invocable.createInvocableContext
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty

internal class FunctionImpl<Import : Any, Input : Any, Output : Any, Export : Any>(
    invoker: Invoker,
    name: String,
    identifier: Short,
    importMapper: FunctionImportMapper<Import, Input>,
    exportMapper: FunctionExportMapper<Export, Output>,
    exportFactory: () -> Export
) : Function<Import, Input, Output, Export>,
    InvocableImpl<Import, Input, Output, Export>(invoker) {

    override val context: InvocableContext<Import, Input, Output, Export> by lazy {
        createInvocableContext(
            identifier = identifier,
            name = name,
            importMapper = importMapper,
            exportMapper = exportMapper,
            exportFactory = exportFactory
        ) { _, _, inputReferences, outputReferences ->
            callFunction(
                identifier = identifier,
                inputVariables = inputReferences.map { variable(it) },
                outputVariables = outputReferences.map { variable(it) }
            )
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Property
///////////////////////////////////////////////////////////////////////////

internal class FunctionProperty<Import : Any, Input : Any, Output : Any, Export : Any>(
    invoker: Invoker,
    identifier: FunctionIdentifier,
    importMapper: FunctionImportMapper<Import, Input>,
    exportMapper: FunctionExportMapper<Export, Output>,
    exportFactory: () -> Export
) : ReadOnlyProperty<Any?, Function<Import, Input, Output, Export>> {

    private var holder: Holder<Import, Input, Output, Export>? =
        Holder(invoker, identifier, importMapper, exportMapper, exportFactory)

    private var instance: Function<Import, Input, Output, Export>? = null

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Function<Import, Input, Output, Export> = instance ?: run {
        checkNotNull(holder).create(property.name).also { function ->
            holder = null
            instance = function
        }
    }

    private class Holder<Import : Any, Input : Any, Output : Any, Export : Any>(
        private val invoker: Invoker,
        private val identifier: FunctionIdentifier,
        private val importMapper: FunctionImportMapper<Import, Input>,
        private val exportMapper: FunctionExportMapper<Export, Output>,
        private val exportFactory: () -> Export
    ) {

        fun create(name: String) = FunctionImpl(
            invoker = invoker,
            name = name,
            identifier = identifier.identifier,
            importMapper = importMapper,
            exportMapper = exportMapper,
            exportFactory = exportFactory
        )
    }
}