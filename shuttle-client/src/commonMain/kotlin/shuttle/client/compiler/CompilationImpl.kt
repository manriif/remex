@file:OptIn(ExperimentalTypeInference::class)

package shuttle.client.compiler

import shuttle.ShuttleBinary
import shuttle.bytecode.Bytecode
import shuttle.bytecode.DebugSymbols
import shuttle.client.compiler.references.ImportVariable
import shuttle.client.compiler.references.LocalVariable
import shuttle.client.compiler.references.VariableImpl
import shuttle.client.compiler.resolvers.IndexResolver
import shuttle.client.compiler.resolvers.InstructionResolver
import shuttle.client.external.Exporter
import shuttle.client.external.ImportResolver
import shuttle.client.program.Program
import shuttle.closeable.UnsafeCloseableScope
import shuttle.getAndIncrementChecking
import shuttle.toShortChecking
import shuttle.value.Value
import kotlin.experimental.ExperimentalTypeInference
import kotlin.reflect.KMutableProperty0

internal class CompilationImpl<Imports> : Compilation<Imports>,
    UnsafeCloseableScope() {

    private val rootBranch = BranchImpl()
    private val localVariables = mutableListOf<LocalVariable<*>>()
    private val importVariables = mutableListOf<ImportVariable<Imports, *>>()
    private val instructionMarkerIndexes = mutableMapOf<InstructionMarker, Short>()

    private var nextInstructionId: Short = 0
    private var localVariableCount: Short = 0
    private var importVariableCount: Short = 0
    private var _currentBranch = rootBranch

    override val id: Int = 0

    override val currentBranch: Node.Branch
        get() = notClosed { _currentBranch }

    ///////////////////////////////////////////////////////////////////////////
    // Variables
    ///////////////////////////////////////////////////////////////////////////

    private inline fun <V : VariableImpl<*>> createVariable(
        counter: KMutableProperty0<Short>,
        list: MutableList<in V>,
        noinline lazyMessage: () -> String,
        compute: () -> V,
    ): V = notClosed {
        getAndIncrementChecking(counter, lazyMessage)
        val variable = compute()
        list.add(variable)
        return variable
    }

    override fun <T> createVariable(
        name: String,
        initialValue: Value<T>
    ): LocalVariable<T> = createVariable(
        counter = ::localVariableCount,
        list = localVariables,
        lazyMessage = { "Reached the maximum number of local variables" },
        compute = { LocalVariable(name, initialValue) }
    )

    override fun <T> createVariable(
        name: String,
        resolver: ImportResolver<Imports, T>
    ): ImportVariable<Imports, T> = createVariable(
        counter = ::importVariableCount,
        list = importVariables,
        lazyMessage = { "Reached the maximum number of import variables" },
        compute = { ImportVariable(name, resolver) }
    )

    ///////////////////////////////////////////////////////////////////////////
    // Nesting
    ///////////////////////////////////////////////////////////////////////////

    private class NestedCompilation<I>(
        parent: Compilation<*>,
        override val id: Int
    ): Compilation<I> {

        override val currentBranch: Node.Branch
            get() = this@CompilationImpl.currentBranch
    }

    override fun <I> nested(): Compilation<I> {
        TODO("Not yet implemented")
    }

    ///////////////////////////////////////////////////////////////////////////
    // Nodes
    ///////////////////////////////////////////////////////////////////////////

    private sealed interface NodeImpl {

        fun contribute(resolver: IndexResolver, builder: Bytecode.Builder)
    }

    private class LeafImpl(private val provider: InstructionResolver) : Node.Leaf, NodeImpl {

        override fun contribute(resolver: IndexResolver, builder: Bytecode.Builder) {
            builder.addInstruction(provider.run {
                resolver.resolve()
            })
        }
    }

    private inner class BranchImpl : Node.Branch, NodeImpl {

        private val nodes = mutableListOf<NodeImpl>()

        override fun add(provider: InstructionResolver): Unit = notClosed {
            getAndIncrementChecking(::nextInstructionId) {
                "Reached the maximum number of instruction: $nextInstructionId"
            }

            nodes.add(LeafImpl(provider))
        }

        override fun add(
            marker: InstructionMarker,
            block: Node.Branch.() -> Unit
        ): Unit = notClosed {
            instructionMarkerIndexes[marker] = nextInstructionId
            val branch = BranchImpl()

            _currentBranch = branch
            block(branch)
            _currentBranch = this

            nodes.add(branch)
        }

        override fun contribute(resolver: IndexResolver, builder: Bytecode.Builder) {
            nodes.forEach { node ->
                node.contribute(resolver, builder)
            }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Compile
    ///////////////////////////////////////////////////////////////////////////

    fun <Exports> compile(
        identifier: Short,
        name: String,
        debug: Boolean,
        exporter: Exporter<Exports>
    ): Program<Imports, Exports> {
        val symbolsBuilder = if (!debug) null else DebugSymbols.builder()
        val variableIndexes = mutableMapOf<VariableImpl<*>, Short>()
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

        val importResolvers = importVariables.mapIndexed { index, variable ->
            variableIndexes[variable] = index.toShortChecking()
            symbolsBuilder?.addImport(variable.name)
            variable.resolver
        }

        val imports = ByteArray(importResolvers.size) { index ->
            importResolvers[index].dataType.id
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
            exporter = exporter,
            resolvers = importResolvers,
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