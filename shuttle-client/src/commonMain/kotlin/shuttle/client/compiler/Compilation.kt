package shuttle.client.compiler

import shuttle.ShuttleBinary
import shuttle.bytecode.Bytecode
import shuttle.bytecode.Symbols
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockException
import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.block.BlockScopeImpl
import shuttle.client.compiler.block.ReturnInterceptor
import shuttle.client.compiler.instruction.InstructionResolver
import shuttle.client.compiler.variable.ConstantVariable
import shuttle.client.compiler.variable.InitializedVariable
import shuttle.client.compiler.variable.UninitializedVariable
import shuttle.client.compiler.variable.Variable
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.closeable.CloseableScope
import shuttle.closeable.UnsafeCloseableScope
import shuttle.getAndIncrementChecking
import shuttle.toShortChecking
import shuttle.value.Value
import shuttle.value.ValueType
import kotlin.jvm.JvmInline

internal class Compilation<R : Any>(interceptor: ReturnInterceptor<R>) : UnsafeCloseableScope() {

    private val state = State()
    private val rootReturnMarker = BlockMarkerImpl(state, this, "${ROOT_BLOCK_NAME}_return")

    val rootBlock: Block<R>
        field = BlockImpl(state, ROOT_BLOCK_NAME, interceptor, rootReturnMarker)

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

        var instructionCount: Short = 0
        var variableCount: Short = 0
    }

    ///////////////////////////////////////////////////////////////////////////
    // Block
    ///////////////////////////////////////////////////////////////////////////

    private class BlockImpl<R : Any>(
        val state: State,
        override val name: String,
        private val interceptor: ReturnInterceptor<R>,
        private val returnMarker: BlockMarker
    ) : Block<R>,
        UnsafeCloseableScope() {

        private val closeListeners = mutableListOf<() -> Unit>()
        override val variables = VariableRegistryImpl(this)

        private var detachedBlock: BlockImpl<*>? = null
        private var detachedBlockCount = 0
        private var markerCount = 0

        fun closeDetached() {
            detachedBlock?.close()?.also { detachedBlock = null }
        }

        override fun addOnCloseListener(listener: () -> Unit): Unit = notClosed {
            closeListeners.add(listener)
        }

        override fun <E : Any> detached(
            name: String,
            interceptor: ReturnInterceptor<E>,
            returnMarker: BlockMarker
        ): Block<E> = notClosed {
            closeDetached()

            val childName = "${this.name}.${name}-${detachedBlockCount++}"
            val childBlock = BlockImpl(state, childName, interceptor, returnMarker)
            detachedBlock = childBlock

            return childBlock
        }

        override fun detached(name: String): Block<R> =
            detached(name, interceptor, returnMarker)

        override fun addInstruction(resolver: InstructionResolver): Unit = notClosed {
            getAndIncrementChecking(state::instructionCount) {
                "Reached the maximum number of instructions"
            }

            closeDetached()
            state.nodes.add(InstructionNode(resolver))
        }

        override fun marker(name: String, mark: Boolean): BlockMarker = notClosed {
            BlockMarkerImpl(state, this, "${this.name}@${name}-${markerCount++}").apply {
                if (mark) {
                    mark()
                }
            }
        }

        override fun scoped(body: BlockScope<R>.() -> Unit): Unit = notClosed {
            try {
                BlockScopeImpl(this, interceptor, returnMarker).use(body)
            } catch (exception: BlockException) {
                exception.intercept(this)
            }
        }

        override fun <T> scoped(body: BlockScope<R>.() -> T): Result<T> = notClosed {
            try {
                Result.success(BlockScopeImpl(this, interceptor, returnMarker).use(body))
            } catch (exception: BlockException) {
                exception.intercept(this)
                Result.failure(exception)
            }
        }

        override fun onClose() {
            closeListeners.forEach { it.invoke() }
            closeDetached()
        }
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
    // Markers
    ///////////////////////////////////////////////////////////////////////////

    private class BlockMarkerImpl(
        private val state: State,
        private val scope: CloseableScope,
        val name: String
    ) : BlockMarker {

        override var isMarked: Boolean = false
            get() = scope.notClosed { field }

        override fun mark() {
            check(!isMarked) {
                "Marker is already marked"
            }

            scope.notClosed {
                state.nodes.add(MarkerNode(this))
                isMarked = true
            }
        }

        override fun toString(): String = name
    }

    ///////////////////////////////////////////////////////////////////////////
    // Variables
    ///////////////////////////////////////////////////////////////////////////

    private class VariableRegistryImpl(private val block: BlockImpl<*>) : VariableRegistry {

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
        rootReturnMarker.mark()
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
            uninitializeds = uninitializeds
        )
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    private companion object {

        const val ROOT_BLOCK_NAME = "<root>"

        const val VARIABLE_KIND_CONSTANT = 'C'
        const val VARIABLE_KIND_INITIALIZED = 'I'
        const val VARIABLE_KIND_UNINITIALIZED = 'U'
    }
}