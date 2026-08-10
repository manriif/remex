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

internal class InvocableContext<Import, Input, Output, Export>(
    val identifier: Short,
    val name: String,
    val binary: Binary,
    val imports: Imports<Import, Input>,
    val exports: Exports<Export, Output>
) {

    internal class Imports<Import, Input>(
        val variables: Map<Short, PullableVariable<Import, *>>,
        val references: List<ImportReference<Import, *>>,
        val mapper: ExtendedImportMapper<Import, Input>,
    )

    internal class Exports<Export, Output>(
        val variables: Map<Short, PushableVariable<Export, *>>,
        val references: List<ExportReference<Export, *>>,
        val mapper: ExtendedExportMapper<Export, Output>,
        val factory: () -> Export
    )
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun <Import, Input, Output, Export> createInvocableContext(
    identifier: Short,
    name: String,
    importMapper: ExtendedImportMapper<Import, Input>,
    exportMapper: ExtendedExportMapper<Export, Output>,
    exportFactory: () -> Export,
    build: BodyScopeImpl<Import, Export>.(
        input: Input,
        output: Output,
        importReferences: List<ImportReference<Import, *>>,
        exportReferences: List<ExportReference<Export, *>>
    ) -> Unit
): InvocableContext<Import, Input, Output, Export> {
    val mutableImportReferences = mutableListOf<ImportReference<Import, *>>()

    val input = ImportMapperScope(mutableImportReferences).use { scope ->
        with(importMapper) { scope.create() }
    }

    val mutableExportReferences = mutableListOf<ExportReference<Export, *>>()

    val output = ExportMapperScope(mutableExportReferences).use { scope ->
        with(exportMapper) { scope.create() }
    }

    val importReferences = mutableImportReferences.toList()
    val exportReferences = mutableExportReferences.toList()
    val pullableVariables = mutableMapOf<Short, PullableVariable<Import, *>>()
    val pushableVariables = mutableMapOf<Short, PushableVariable<Export, *>>()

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
        imports = InvocableContext.Imports(
            variables = pullableVariables.toMap(),
            references = importReferences,
            mapper = importMapper
        ),
        exports = InvocableContext.Exports(
            variables = pushableVariables.toMap(),
            references = exportReferences,
            mapper = exportMapper,
            factory = exportFactory
        )
    )
}