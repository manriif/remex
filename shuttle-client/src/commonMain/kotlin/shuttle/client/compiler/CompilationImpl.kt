@file:OptIn(ExperimentalTypeInference::class)

package shuttle.client.compiler

import shuttle.ShuttleBinary
import shuttle.bytecode.Bytecode
import shuttle.bytecode.DebugSymbols
import shuttle.client.compiler.instruction.IndexResolver
import shuttle.client.compiler.instruction.InstructionMarker
import shuttle.client.compiler.instruction.InstructionResolver
import shuttle.client.compiler.references.ExportVariable
import shuttle.client.compiler.references.ImportVariable
import shuttle.client.compiler.references.LocalVariable
import shuttle.client.compiler.references.VariableImpl
import shuttle.client.external.Exporter
import shuttle.client.external.Instantiator
import shuttle.client.external.Importer
import shuttle.client.program.Program
import shuttle.closeable.UnsafeCloseableScope
import shuttle.getAndIncrementChecking
import shuttle.toShortChecking
import shuttle.value.ValueType
import shuttle.value.Value
import kotlin.experimental.ExperimentalTypeInference
import kotlin.reflect.KMutableProperty0

internal class CompilationImpl<Imports>(override val name: String) :
    Compilation<Imports>,
    UnsafeCloseableScope() {

    private val instructionMarkerIndexes = mutableMapOf<InstructionMarker, Short>()
    private val localVariables = mutableListOf<LocalVariable<*, *>>()
    private val importVariables = mutableListOf<ImportVariable<Imports, *>>()
    private val exportVariables = mutableListOf<ExportVariable<Imports, *>>()
    private val rootBranch = Branch(0)

    private var currentBranch = rootBranch
    private var nextBlockId: Short = 0
    private var nextInstructionId: Short = 0
    private var localVariableCount: Short = 0
    private var importVariableCount: Short = 0

    override val currentBlock: Block
        get() = notClosed { currentBranch }

    ///////////////////////////////////////////////////////////////////////////
    // Variables
    ///////////////////////////////////////////////////////////////////////////

    private inline fun <V : VariableImpl<*, *>> createVariable(
        counter: KMutableProperty0<Short>,
        list: MutableList<in V>,
        baseName: String,
        noinline lazyMessage: () -> String,
        compute: (name: String) -> V,
    ): V = notClosed {
        getAndIncrementChecking(counter, lazyMessage)

        val variableName = "${name}_${currentBranch.id}#$baseName"
        val variable = compute(variableName)

        list.add(variable)
        return variable
    }

    override fun <T> createVariable(
        name: String,
        type: ValueType<T>,
        initialValue: T
    ): LocalVariable<Imports, T> = createVariable(
        counter = ::localVariableCount,
        list = localVariables,
        baseName = name,
        lazyMessage = { "Reached the maximum number of local variables" },
        compute = { LocalVariable(it, type, initialValue) }
    )

    override fun <T> createVariable(
        name: String,
        importer: Importer<Imports, T>
    ): ImportVariable<Imports, T> = createVariable(
        counter = ::importVariableCount,
        list = importVariables,
        baseName = name,
        lazyMessage = { "Reached the maximum number of import variables" },
        compute = { ImportVariable(it, importer) }
    )

    override fun <T> createVariable(
        name: String,
        exporter: Exporter<T>
    ): ExportVariable<Imports, T> {

    }

    ///////////////////////////////////////////////////////////////////////////
    // Nodes
    ///////////////////////////////////////////////////////////////////////////

    private sealed interface Node {

        fun contribute(resolver: IndexResolver, builder: Bytecode.Builder)
    }

    private class Leaf(private val provider: InstructionResolver) : Node {

        override fun contribute(resolver: IndexResolver, builder: Bytecode.Builder) {
            builder.addInstruction(provider.run {
                resolver.resolve()
            })
        }
    }

    private inner class Branch(val id: Short) : Node, Block {

        private val nodes = mutableListOf<Node>()

        override fun addInstruction(provider: InstructionResolver): Unit = notClosed {
            getAndIncrementChecking(::nextInstructionId) {
                "Reached the maximum number of instructions"
            }

            nodes.add(Leaf(provider))
        }

        override fun <R> block(
            marker: InstructionMarker,
            block: Block.() -> R
        ): R = notClosed {
            val branch = Branch(
                getAndIncrementChecking(::nextBlockId) {
                    "Reached the maximum number of blocks"
                }
            )

            instructionMarkerIndexes[marker] = nextInstructionId
            currentBranch = branch
            val result = block(branch)
            currentBranch = this

            nodes.add(branch)
            return result
        }

        override fun contribute(resolver: IndexResolver, builder: Bytecode.Builder) {
            nodes.forEach { node ->
                node.contribute(resolver, builder)
            }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Bytecode
    ///////////////////////////////////////////////////////////////////////////

    fun <Exports> toProgram(
        identifier: Short,
        name: String,
        debug: Boolean,
        instantiator: Instantiator<Exports>
    ): Program<Imports, Exports> {
        val symbolsBuilder = if (!debug) null else DebugSymbols.builder()
        val variableIndexes = mutableMapOf<VariableImpl<*, *>, Short>()
        val constants = mutableListOf<Value<*>>()
        val locals = mutableListOf<Value<*>>()

        localVariables.forEach { variable ->
            if (variable.isConstant) {
                variableIndexes[variable] = constants.size.toShortChecking()
                constants.add(variable.initialValue)
                symbolsBuilder?.addConstant(variable.name)
            } else {
                variableIndexes[variable] = locals.size.toShortChecking()
                locals.add(variable.initialValue)
                symbolsBuilder?.addLocal(variable.name)
            }
        }

        val importers = importVariables.mapIndexed { index, variable ->
            variableIndexes[variable] = index.toShortChecking()
            symbolsBuilder?.addImport(variable.name)
            variable.importer
        }

        val exporters =

        val imports = ByteArray(importers.size) { index ->
            importers[index].type.id
        }

        val indexResolver = IndexResolver(
            variableIndexes = variableIndexes,
            instructionMarkerIndexes = instructionMarkerIndexes
        )

        val bytecode = Bytecode.build {
            rootBranch.contribute(indexResolver, this)
        }

        val debugSymbols = symbolsBuilder?.build()

        return Program(
            identifier = identifier,
            name = name,
            instantiator = instantiator,
            importers = importers,
            symbols = debugSymbols,
            binary = ShuttleBinary(
                code = bytecode,
                constants = constants,
                locals = locals,
                imports = imports
            )
        )
    }
}