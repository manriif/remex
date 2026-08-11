package shuttle.client.invocable

import shuttle.ShuttleBinary
import shuttle.bytecode.BytecodeWriter
import shuttle.client.program.FrameScopeImpl
import shuttle.client.program.PullableVariable
import shuttle.client.program.PushableVariable
import shuttle.client.program.VariableRegistry

internal val UnitExportFactory = {}

internal class InvocableContext<Imports, Exports>(
    val identifier: Short,
    val name: String,
    val importedVariables: Map<Short, PullableVariable<Imports, *>>,
    val exportedVariables: Map<Short, PushableVariable<Exports, *>>,
    val exportFactory: () -> Exports,
    val binary: ShuttleBinary
)

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun <Imports, Exports> createInvocableContext(
    identifier: Short,
    name: String,
    exportFactory: () -> Exports,
    build: FrameScopeImpl<Imports, Exports>.(registry: VariableRegistry<Imports, Exports>) -> Unit
): InvocableContext<Imports, Exports> {
    val pullableVariables = mutableMapOf<Short, PullableVariable<Imports, *>>()
    val pushableVariables = mutableMapOf<Short, PushableVariable<Exports, *>>()

    val registry = VariableRegistry(
        importVariables = pullableVariables,
        exportVariables = pushableVariables
    )

    val bytecode = BytecodeWriter()

    FrameScopeImpl(registry, bytecode, 0).use { scope ->
        build(scope)
    }

    // TODO binary

    return InvocableContext(
        identifier = identifier,
        name = name,
        binary = ShuttleBinary(
            code = bytecode.toByteCode(),
            constants = emptyList(),
            locals = emptyList(),
            externals = 0
        ),
        importedVariables = pullableVariables.toMap(),
        exportedVariables = pushableVariables.toMap(),
        exportFactory = exportFactory
    )
}