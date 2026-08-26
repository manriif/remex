package shuttle.client.program

import shuttle.ShuttleBinary
import shuttle.bytecode.BytecodeWriter
import shuttle.client.reference.ExportResolver
import shuttle.client.reference.ImportResolver
import shuttle.client.compiler.Node
import shuttle.client.compiler.Branch
import shuttle.client.compiler.CompilationMetadata
import shuttle.client.compiler.ProgramScopeImpl
import shuttle.client.reference.ExportVariable
import shuttle.client.reference.ImportVariable
import shuttle.client.reference.LocalVariable
import shuttle.client.reference.Variable
import shuttle.client.reference.VariableRegistry
import shuttle.toShortChecking
import shuttle.value.DataType
import shuttle.value.Value

internal class Program<Imports, Exports>(
    val identifier: Short,
    val name: String,
    val importResolvers: Map<Short, ImportResolver<Imports, *>>,
    val exportResolvers: Map<Short, ExportResolver<Exports, *>>,
    val exportFactory: () -> Exports,
    val binary: ShuttleBinary
)

///////////////////////////////////////////////////////////////////////////
// Compilation
///////////////////////////////////////////////////////////////////////////

internal fun <Imports, Exports> compileProgram(
    identifier: Short,
    name: String,
    exportFactory: () -> Exports,
    build: ProgramScopeImpl<Imports, Exports>.() -> Unit
): Program<Imports, Exports> {
    val localVariables = mutableListOf<LocalVariable<*>>()
    val importVariables = mutableListOf<ImportVariable<Imports, *>>()
    val exportVariables = mutableListOf<ExportVariable<Exports, *>>()

    val registry = VariableRegistry(
        localVariables = localVariables,
        importVariables = importVariables,
        exportVariables = exportVariables
    )

    val rootBranch = Branch()
    val frameScope = ProgramScopeImpl(rootBranch, registry)

    frameScope.build()
    frameScope.close()
    registry.close()

    val variableIndexes = mutableMapOf<Variable<*>, Short>()
    val importResolvers = mutableMapOf<Short, ImportResolver<Imports, *>>()
    val exportResolvers = mutableMapOf<Short, ExportResolver<Exports, *>>()
    val constants = mutableListOf<Value<*>>()
    val locals = mutableListOf<Value<*>>()
    val externals = mutableListOf<DataType<*>>()

    localVariables.forEach { variable ->
        if (variable.isConstant) {
            variableIndexes[variable] = constants.size.toShortChecking()
            constants.add(variable.initialValue)
        } else {
            variableIndexes[variable] = locals.size.toShortChecking()
            locals.add(variable.initialValue)
        }
    }

    importVariables.forEach { variable ->
        val index = externals.size.toShortChecking()
        variableIndexes[variable] = index
        importResolvers[index] = variable.resolver
        externals.add(variable.dataType)
    }

    exportVariables.forEach { variable ->
        val index = externals.size.toShortChecking()
        variableIndexes[variable] = index
        exportResolvers[index] = variable.resolver
        externals.add(variable.dataType)
    }

    val bytecode = BytecodeWriter()
    val compilation = CompilationMetadata(variableIndexes)

    fun Node.resolve() {
        when (this) {
            is Branch -> this.nodes.forEach { it.resolve() }
            is Leaf -> bytecode.addInstruction(compilation.resolve())
        }
    }

    rootBranch.resolve()
    compilation.close()

    return Program(
        identifier = identifier,
        name = name,
        binary = ShuttleBinary(
            code = bytecode.toByteCode(),
            constants = constants,
            locals = locals,
            externals = externals
        ),
        importResolvers = importResolvers,
        exportResolvers = exportResolvers,
        exportFactory = exportFactory
    )
}