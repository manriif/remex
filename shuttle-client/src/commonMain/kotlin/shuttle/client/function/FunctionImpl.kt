package shuttle.client.function

import shuttle.client.invocable.InvocableContext
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.Invoker
import shuttle.client.invocable.createInvocableContext
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty

internal class FunctionImpl<Imports : Any, Inputs : Any, Outputs : Any, Exports : Any>(
    invoker: Invoker,
    name: String,
    identifier: Short,
    importMapper: FunctionImportMapper<Imports, Inputs>,
    exportMapper: FunctionExportMapper<Exports, Outputs>,
    exportFactory: () -> Exports
) : Function<Imports, Inputs, Outputs, Exports>,
    InvocableImpl<Imports, Inputs, Outputs, Exports>(invoker) {

    override val context: InvocableContext<Imports, Inputs, Outputs, Exports> by lazy {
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

internal class FunctionProperty<Imports : Any, Inputs : Any, Outputs : Any, Exports : Any>(
    invoker: Invoker,
    identifier: FunctionIdentifier,
    importMapper: FunctionImportMapper<Imports, Inputs>,
    exportMapper: FunctionExportMapper<Exports, Outputs>,
    exportFactory: () -> Exports
) : ReadOnlyProperty<Any?, Function<Imports, Inputs, Outputs, Exports>> {

    private var holder: Holder<Imports, Inputs, Outputs, Exports>? =
        Holder(invoker, identifier, importMapper, exportMapper, exportFactory)

    private var instance: Function<Imports, Inputs, Outputs, Exports>? = null

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Function<Imports, Inputs, Outputs, Exports> = instance ?: run {
        checkNotNull(holder).create(property.name).also { function ->
            holder = null
            instance = function
        }
    }

    private class Holder<Imports : Any, Inputs : Any, Outputs : Any, Exports : Any>(
        private val invoker: Invoker,
        private val identifier: FunctionIdentifier,
        private val importMapper: FunctionImportMapper<Imports, Inputs>,
        private val exportMapper: FunctionExportMapper<Exports, Outputs>,
        private val exportFactory: () -> Exports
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