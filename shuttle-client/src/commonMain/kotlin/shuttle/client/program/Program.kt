package shuttle.client.program

import shuttle.ShuttleBinary
import shuttle.value.Value
import shuttle.bytecode.BytecodeWriter
import shuttle.client.external.ExportResolver
import shuttle.client.external.ImportResolver
import shuttle.client.program.compile.CompilerElement
import shuttle.client.program.compile.Frame
import shuttle.client.program.compile.InstructionResolver
import shuttle.client.program.compile.ProgramCompiler
import shuttle.client.program.variable.ExportVariable
import shuttle.client.program.variable.ImportVariable
import shuttle.client.program.variable.LocalVariable
import shuttle.client.program.variable.VariableImpl
import shuttle.client.program.variable.VariableRegistry
import shuttle.toShortChecking
import shuttle.value.DataType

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
    build: ProgramScopeImpl<Imports, Exports>.(
        registry: VariableRegistry<Imports, Exports>,
        importVariables: List<ImportVariable<Imports, *>>,
        exportVariables: List<ExportVariable<Exports, *>>,
    ) -> Unit
): Program<Imports, Exports> {
    val localVariables = mutableListOf<LocalVariable<*>>()
    val importVariables = mutableListOf<ImportVariable<Imports, *>>()
    val exportVariables = mutableListOf<ExportVariable<Exports, *>>()
    val rootFrame = Frame()

    VariableRegistry(
        localVariables = localVariables,
        importVariables = importVariables,
        exportVariables = exportVariables
    ).use { registry ->
        ProgramScopeImpl(rootFrame, registry).use { scope ->
            build(scope, registry, importVariables, exportVariables)
        }
    }

    val variableIndexes = mutableMapOf<VariableImpl<*>, Short>()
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
        importResolvers[index] = variable.resolver()
        externals.add(variable.dataType)
    }

    exportVariables.forEach { variable ->  
        val index = externals.size.toShortChecking()
        variableIndexes[variable] = index
        exportResolvers[index] = variable.resolver()
        externals.add(variable.dataType)
    }

    val bytecode = BytecodeWriter()
    val compiler = ProgramCompiler(variableIndexes)

    fun CompilerElement.resolve() {
        when (this) {
            is Frame -> this.elements.forEach { it.resolve() }
            is InstructionResolver -> bytecode.addInstruction(compiler.resolve())
        }
    }

    rootFrame.resolve()
    compiler.close()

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