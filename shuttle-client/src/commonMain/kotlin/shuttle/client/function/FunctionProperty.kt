package shuttle.client.function

import shuttle.client.external.ExportDescriptor
import shuttle.client.external.ExportDescriptorScope
import shuttle.client.external.ImportDescriptor
import shuttle.client.external.ImportDescriptorScope
import shuttle.client.helpers.NamedInstance
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.Invoker
import shuttle.client.program.compileProgram
import shuttle.instruction.ProcedureScope
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty

internal class FunctionProperty<Imports : Any, Exports : Any>(
    invoker: Invoker,
    scope: ProcedureScope,
    identifier: Short,
    importDescriptor: ImportDescriptor<Imports>,
    exportDescriptor: ExportDescriptor<Exports>,
    exportFactory: () -> Exports
) : ReadOnlyProperty<FunctionContainer, Invocable<Imports, Exports>> {

    private val instance = NamedInstance { name ->
        InvocableImpl(
            invoker = invoker,
            program = compileProgram(
                identifier = identifier,
                name = name,
                exportFactory = exportFactory
            ) { registry, importVariables, exportVariables ->
                ImportDescriptorScope(registry).use { scope ->
                    importDescriptor.run { scope.describe() }
                }

                ExportDescriptorScope(registry).use { scope ->
                    exportDescriptor.run { scope.describe() }
                }

                callProcedure(
                    scope = scope,
                    identifier = identifier,
                    inputVariables = importVariables.toList(),
                    outputVariables = exportVariables.toList()
                )
            }
        )
    }

    override fun getValue(
        thisRef: FunctionContainer,
        property: KProperty<*>
    ): Invocable<Imports, Exports> = instance.getOrCreate(property)
}