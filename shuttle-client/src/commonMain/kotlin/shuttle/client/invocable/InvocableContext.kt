package shuttle.client.invocable

import shuttle.Binary
import shuttle.bytecode.BytecodeWriter
import shuttle.client.program.BodyScopeImpl
import shuttle.client.reference.ExportMapperScope
import shuttle.client.reference.ExportReference
import shuttle.client.reference.ExtendedExportMapper
import shuttle.client.reference.ExtendedImportMapper
import shuttle.client.reference.ImportMapperScope
import shuttle.client.reference.ImportReference
import shuttle.client.reference.PullableVariable
import shuttle.client.reference.PushableVariable
import shuttle.client.reference.VariableRegistry

internal class InvocableContext<Imports, Inputs, Outputs, Exports>(
    val identifier: Short,
    val name: String,
    val binary: Binary,
    val imports: InvocationImports<Imports, Inputs>,
    val exports: InvocationExports<Exports, Outputs>
)

internal class InvocationImports<Imports, Inputs>(
    val variables: Map<Short, PullableVariable<Imports, *>>,
    val references: List<ImportReference<Imports, *>>,
    val mapper: ExtendedImportMapper<Imports, Inputs>,
)

internal class InvocationExports<Exports, Outputs>(
    val variables: Map<Short, PushableVariable<Exports, *>>,
    val references: List<ExportReference<Exports, *>>,
    val mapper: ExtendedExportMapper<Exports, Outputs>,
    val factory: () -> Exports
)

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun <Imports, Inputs, Outputs, Exports> createInvocableContext(
    identifier: Short,
    name: String,
    importMapper: ExtendedImportMapper<Imports, Inputs>,
    exportMapper: ExtendedExportMapper<Exports, Outputs>,
    exportFactory: () -> Exports,
    build: BodyScopeImpl<Imports, Exports>.(
        input: Inputs,
        output: Outputs,
        importReferences: List<ImportReference<Imports, *>>,
        exportReferences: List<ExportReference<Exports, *>>
    ) -> Unit
): InvocableContext<Imports, Inputs, Outputs, Exports> {
    val mutableImportsReferences = mutableListOf<ImportReference<Imports, *>>()

    val input = ImportMapperScope(mutableImportsReferences).use { scope ->
        with(importMapper) { scope.create() }
    }

    val mutableExportsReferences = mutableListOf<ExportReference<Exports, *>>()

    val output = ExportMapperScope(mutableExportsReferences).use { scope ->
        with(exportMapper) { scope.create() }
    }

    val importReferences = mutableImportsReferences.toList()
    val exportReferences = mutableExportsReferences.toList()
    val pullableVariables = mutableMapOf<Short, PullableVariable<Imports, *>>()
    val pushableVariables = mutableMapOf<Short, PushableVariable<Exports, *>>()

    val registry = VariableRegistry(
        pullableVariables = pullableVariables,
        pushableVariables = pushableVariables
    )

    val bytecode = BytecodeWriter()

    BodyScopeImpl(registry, bytecode, 0).use { scope ->
        build(scope, input, output, importReferences, exportReferences)
    }

    // TODO binary

    return InvocableContext(
        identifier = identifier,
        name = name,
        binary = Binary(
            code = bytecode.toByteCode(),
            constants = emptyList(),
            locals = emptyList(),
            imports = emptyList(),
            exports = emptyList()
        ),
        imports = InvocationImports(
            variables = pullableVariables.toMap(),
            references = importReferences,
            mapper = importMapper
        ),
        exports = InvocationExports(
            variables = pushableVariables.toMap(),
            references = exportReferences,
            mapper = exportMapper,
            factory = exportFactory
        )
    )
}