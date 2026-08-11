package shuttle.client.function

import shuttle.client.invocable.InvocableContext
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.Invoker
import shuttle.client.invocable.createInvocableContext
import shuttle.client.program.ExportVariable
import shuttle.client.program.ImportVariable
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty

internal class FunctionImpl<Imports : Any,  Exports : Any>(
    invoker: Invoker,
    name: String,
    identifier: Short,
    importDescriptor: ImportDescriptor<Imports>,
    exportDescriptor: ExportDescriptor<Exports>,
    exportFactory: () -> Exports
) : Function<Imports, Exports>,
    InvocableImpl<Imports, Exports>(invoker) {

    override val context: InvocableContext<Imports, Exports> by lazy {
        createInvocableContext(
            identifier = identifier,
            name = name,
            exportFactory = exportFactory
        ) { registry ->
            val importVariables = mutableListOf<ImportVariable<Imports, *>>()
            val exportVariables = mutableListOf<ExportVariable<Exports, *>>()

            ImportDescriptorScope(registry).use { scope ->
                importDescriptor.run { scope.describe() }
            }

            ExportDescriptorScope(registry).use { scope ->
                exportDescriptor.run { scope.describe() }
            }

            // TODO keep only the KProperties and declare the variables
            callFunction(
                identifier = identifier,
                inputVariables = importVariables.map { declare() },
                outputVariables = outputReferences.map { declare(it) }
            )
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Property
///////////////////////////////////////////////////////////////////////////

internal class FunctionProperty<Imports : Any, Exports : Any>(
    invoker: Invoker,
    identifier: FunctionIdentifier,
    importDescriptor: ImportDescriptor<Imports>,
    exportDescriptor: ExportDescriptor<Exports>,
    exportFactory: () -> Exports
) : ReadOnlyProperty<Any?, Function<Imports, Exports>> {

    private var holder: Holder<Imports, Exports>? =
        Holder(invoker, identifier, importDescriptor, exportDescriptor, exportFactory)

    private var instance: Function<Imports, Exports>? = null

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Function<Imports, Exports> = instance ?: run {
        checkNotNull(holder).create(property.name).also { function ->
            holder = null
            instance = function
        }
    }

    private class Holder<Imports : Any, Exports : Any>(
        private val invoker: Invoker,
        private val identifier: FunctionIdentifier,
        private val importDescriptor: ImportDescriptor<Imports>,
        private val exportDescriptor: ExportDescriptor<Exports>,
        private val exportFactory: () -> Exports
    ) {

        fun create(name: String) = FunctionImpl(
            invoker = invoker,
            name = name,
            identifier = identifier.identifier,
            importDescriptor = importDescriptor,
            exportDescriptor = exportDescriptor,
            exportFactory = exportFactory
        )
    }
}