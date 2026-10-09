package shuttle.client.compiler

import shuttle.ShuttleBinary
import shuttle.bytecode.Bytecode
import shuttle.bytecode.Symbols
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.block.BlockScopeImpl
import shuttle.client.compiler.block.ReturnException
import shuttle.client.compiler.instruction.InstructionResolver
import shuttle.client.compiler.variable.ConstantVariable
import shuttle.client.compiler.variable.ExportedVariable
import shuttle.client.compiler.variable.ImportedVariable
import shuttle.client.compiler.variable.InitializedVariable
import shuttle.client.compiler.variable.UninitializedVariable
import shuttle.client.compiler.variable.Variable
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.closeable.UnsafeCloseableScope
import shuttle.getAndIncrementChecking
import shuttle.toShortChecking
import shuttle.value.Value
import shuttle.value.ValueType
import kotlin.jvm.JvmInline

internal class Compilation : UnsafeCloseableScope() {

    private val state = State()

    val rootBlock: Block
        field = BlockImpl(ROOT_BLOCK_NAME, state)

    ///////////////////////////////////////////////////////////////////////////
    // State
    ///////////////////////////////////////////////////////////////////////////

    override fun onClose() {
        rootBlock.close()
    }

    private class State {
        val nodes = mutableListOf<Node>()

        val constants = mutableListOf<ConstantVariable<*>>()
        val initializeds = mutableListOf<InitializedVariable<*>>()
        val uninitializeds = mutableListOf<UninitializedVariable<*>>()
        val importeds = mutableListOf<ImportedVariable<*>>()
        val exporteds = mutableListOf<ExportedVariable<*>>()

        var instructionCount: Short = 0
        var variableCount: Short = 0
    }

    ///////////////////////////////////////////////////////////////////////////
    // Block
    ///////////////////////////////////////////////////////////////////////////

    private class BlockImpl(
        override val name: String,
        val state: State
    ) : Block,
        UnsafeCloseableScope() {

        private val closeListeners = mutableListOf<() -> Unit>()
        override val variables = VariableRegistryImpl(this)

        private var detachedBlock: BlockImpl? = null
        private var detachedBlockCount = 0
        private var markerCount = 0

        fun closeDetached() {
            detachedBlock?.close()?.also { detachedBlock = null }
        }

        override fun addOnCloseListener(listener: () -> Unit): Unit = notClosed {
            closeListeners.add(listener)
        }

        override fun detached(name: String): Block = notClosed {
            closeDetached()
            BlockImpl("${this.name}.${name}-${detachedBlockCount++}", state)
        }

        override fun addInstruction(resolver: InstructionResolver): Unit = notClosed {
            getAndIncrementChecking(state::instructionCount) {
                "Reached the maximum number of instructions"
            }

            closeDetached()
            state.nodes.add(InstructionNode(resolver))
        }

        override fun marker(name: String, mark: Boolean): BlockMarker = notClosed {
            BlockMarkerImpl("${this.name}@${name}-${markerCount++}", this).apply {
                if (mark) {
                    mark()
                }
            }
        }

        override fun scoped(body: BlockScope.() -> Unit): Unit = notClosed {
            try {
                BlockScopeImpl(this).use(body)
            } catch (exception: ReturnException) {
                exception.intercept(this)
            }
        }

        override fun <T> scoped(body: BlockScope.() -> T): Result<T> = notClosed {
            try {
                Result.success(BlockScopeImpl(this).use(body))
            } catch (exception: ReturnException) {
                exception.intercept(this)
                Result.failure(exception)
            }
        }

        override fun onClose() {
            closeListeners.forEach { it.invoke() }
            closeDetached()
        }
    }

    private class BlockMarkerImpl(
        val name: String,
        private val block: BlockImpl
    ) : BlockMarker {

        override var isMarked: Boolean = false
            get() = block.notClosed { field }

        override fun mark() {
            check(!isMarked) {
                "Marker is already marked"
            }

            block.notClosed {
                block.state.nodes.add(MarkerNode(this))
                isMarked = true
            }
        }

        override fun toString(): String = name
    }

    private class BlockMarkerResolverImpl(private val markerIndexes: Map<BlockMarker, Short>) :
        BlockMarkerResolver,
        UnsafeCloseableScope() {

        override val BlockMarker.index: Short
            get() = checkNotNull(markerIndexes[this]) {
                "Unreferenced instruction marker: $this"
            }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Variables
    ///////////////////////////////////////////////////////////////////////////

    private class VariableRegistryImpl(private val block: BlockImpl) : VariableRegistry {

        private inline fun <V : Variable<*>> createVariable(
            kind: Char,
            name: String,
            getList: State.() -> MutableList<in V>,
            createVariable: (index: Short, label: String) -> V,
        ): V = block.notClosed {
            getAndIncrementChecking(block.state::variableCount) {
                "Reached the maximum number of variables"
            }

            val list = getList(block.state)
            val index = list.size.toShortChecking()
            val label = "$kind:${block.name}#${name}_$index"
            val variable = createVariable(index, label)

            list.add(variable)
            return variable
        }

        override fun <T> createConstant(
            name: String,
            value: Value<T>
        ): ConstantVariable<T> = createVariable(
            kind = VARIABLE_KIND_CONSTANT,
            name = name,
            getList = State::constants
        ) { index, label ->
            ConstantVariable(index, name, label, value)
        }

        override fun <T> createInitialized(
            name: String,
            initialValue: Value<T>
        ): InitializedVariable<T> = createVariable(
            kind = VARIABLE_KIND_INITIALIZED,
            name = name,
            getList = State::initializeds
        ) { index, label ->
            InitializedVariable(index, name, label, initialValue)
        }

        override fun <T> createUninitialized(
            name: String,
            type: ValueType<T>
        ): UninitializedVariable<T> = createVariable(
            kind = VARIABLE_KIND_UNINITIALIZED,
            name = name,
            getList = State::uninitializeds
        ) { index, label ->
            UninitializedVariable(index, name, label, type)
        }

        override fun <T> createImported(
            name: String,
            type: ValueType<T>,
        ): ImportedVariable<T> = createVariable(
            kind = VARIABLE_KIND_IMPORTED,
            name = name,
            getList = State::importeds
        ) { index, label ->
            ImportedVariable(index, name, label, type)
        }

        override fun <T> createExported(
            name: String,
            type: ValueType<T>
        ): ExportedVariable<T> = createVariable(
            kind = VARIABLE_KIND_EXPORTED,
            name = name,
            getList = State::exporteds
        ) { index, label ->
            ExportedVariable(index, name, label, type)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Nodes
    ///////////////////////////////////////////////////////////////////////////

    private sealed interface Node {

        fun preResolve(compile: BinaryBuilder)

        fun postResolve(resolver: BlockMarkerResolver, builder: Bytecode.Builder)
    }

    @JvmInline
    private value class InstructionNode(private val provider: InstructionResolver) : Node {

        override fun preResolve(compile: BinaryBuilder) = compile.incrementInstruction()

        override fun postResolve(resolver: BlockMarkerResolver, builder: Bytecode.Builder) {
            builder.addInstruction(provider.run {
                resolver.resolve()
            })
        }
    }

    @JvmInline
    private value class MarkerNode(private val marker: BlockMarkerImpl) : Node {

        override fun preResolve(compile: BinaryBuilder) = compile.resolveMarker(marker)

        override fun postResolve(resolver: BlockMarkerResolver, builder: Bytecode.Builder) = Unit
    }

    ///////////////////////////////////////////////////////////////////////////
    // Compile
    ///////////////////////////////////////////////////////////////////////////

    private class BinaryBuilder(private val symbolBuilder: Symbols.Builder?) {

        private var nextInstructionId: Short = 0
        private val markerIndexes = mutableMapOf<BlockMarker, Short>()

        inline fun <V : Variable<*>, reified T> transformVariables(
            variables: List<V>,
            setSymbol: Symbols.Builder.(String) -> Unit,
            transform: (V) -> T
        ): Array<T> = Array(variables.size) { index ->
            val variable = variables[index]
            symbolBuilder?.setSymbol(variable.label)
            transform(variable)
        }

        fun incrementInstruction() {
            nextInstructionId++
        }

        fun resolveMarker(marker: BlockMarkerImpl) {
            check(markerIndexes.put(marker, nextInstructionId) == null) {
                "Block marker ${marker.name} was already processed"
            }
        }

        fun markerResolver(): BlockMarkerResolver = BlockMarkerResolverImpl(markerIndexes.toMap())
    }

    fun toBinary(symbolBuilder: Symbols.Builder?): ShuttleBinary = notClosed {
        rootBlock.closeDetached()

        val binaryBuilder = BinaryBuilder(symbolBuilder)

        val constants = binaryBuilder.transformVariables(
            variables = state.constants,
            setSymbol = Symbols.Builder::addConstant,
            transform = ConstantVariable<*>::value
        )

        val initializeds = binaryBuilder.transformVariables(
            variables = state.initializeds,
            setSymbol = Symbols.Builder::addInitialized,
            transform = InitializedVariable<*>::initialValue
        )

        val uninitializeds = binaryBuilder.transformVariables(
            variables = state.uninitializeds,
            setSymbol = Symbols.Builder::addUninitialized,
            transform = UninitializedVariable<*>::type
        )

        val importeds = binaryBuilder.transformVariables(
            variables = state.importeds,
            setSymbol = Symbols.Builder::addImported,
            transform = ImportedVariable<*>::type
        )

        val exporteds = binaryBuilder.transformVariables(
            variables = state.exporteds,
            setSymbol = Symbols.Builder::addExported,
            transform = ExportedVariable<*>::type
        )

        state.nodes.forEach { node ->
            node.preResolve(binaryBuilder)
        }

        val markerResolver = binaryBuilder.markerResolver()

        val code = Bytecode.build {
            state.nodes.forEach { node ->
                node.postResolve(markerResolver, this)
            }
        }

        return ShuttleBinary(
            code = code,
            constants = constants,
            initializeds = initializeds,
            uninitializeds = uninitializeds,
            importeds = importeds,
            exporteds = exporteds
        )
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    private companion object {

        const val ROOT_BLOCK_NAME = "<root>"

        const val VARIABLE_KIND_CONSTANT = 'C' // Constant
        const val VARIABLE_KIND_INITIALIZED = 'G' // Global
        const val VARIABLE_KIND_UNINITIALIZED = 'L' // Lateinit
        const val VARIABLE_KIND_IMPORTED = 'I' // Imported
        const val VARIABLE_KIND_EXPORTED = 'E' // Exported
    }
}