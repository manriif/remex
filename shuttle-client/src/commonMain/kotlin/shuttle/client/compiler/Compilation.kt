package shuttle.client.compiler

import shuttle.ShuttleBinary
import shuttle.bytecode.Bytecode
import shuttle.bytecode.Symbols
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockInterruption
import shuttle.client.compiler.block.Label
import shuttle.client.compiler.block.BlockLabelResolver
import shuttle.client.dsl.BlockScope
import shuttle.client.compiler.block.BlockScopeImpl
import shuttle.client.compiler.block.ReturnInterceptor
import shuttle.client.compiler.instruction.PendingInstruction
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
    private val rootLabel = LabelImpl(state, this, "${ROOT_BLOCK_NAME}_return")

    val rootBlock: Block<R>
        field = BlockImpl(state, ROOT_BLOCK_NAME, interceptor, rootLabel)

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
        private val returnLabel: Label
    ) : Block<R>,
        UnsafeCloseableScope() {

        private val closeListeners = mutableListOf<() -> Unit>()
        override val variables = VariableRegistryImpl(this)

        private var childBlock: BlockImpl<*>? = null
        private var childBlockCount = 0
        private var labelCount = 0

        fun closeDetached() {
            childBlock?.close()?.also { childBlock = null }
        }

        override fun addOnCloseListener(listener: () -> Unit): Unit = notClosed {
            closeListeners.add(listener)
        }

        override fun <E : Any> child(
            name: String,
            interceptor: ReturnInterceptor<E>,
            returnLabel: Label
        ): Block<E> = notClosed {
            closeDetached()

            val childName = "${this.name}.${name}-${childBlockCount++}"
            val childBlock = BlockImpl(state, childName, interceptor, returnLabel)
            this@BlockImpl.childBlock = childBlock

            return childBlock
        }

        override fun child(name: String): Block<R> =
            child(name, interceptor, returnLabel)

        override fun addInstruction(resolver: PendingInstruction): Unit = notClosed {
            getAndIncrementChecking(state::instructionCount) {
                "Reached the maximum number of instructions"
            }

            closeDetached()
            state.nodes.add(InstructionNode(resolver))
        }

        override fun label(name: String, place: Boolean): Label = notClosed {
            LabelImpl(state, this, "${this.name}@${name}-${labelCount++}", ::closeDetached).apply {
                if (place) {
                    place()
                }
            }
        }

        override fun scoped(body: BlockScope<R>.() -> Unit): Unit = notClosed {
            try {
                BlockScopeImpl(this, interceptor, returnLabel).use(body)
            } catch (interruption: BlockInterruption) {
                interruption.emit(this)
            }
        }

        override fun <T> scoped(body: BlockScope<R>.() -> T): Result<T> = notClosed {
            try {
                Result.success(BlockScopeImpl(this, interceptor, returnLabel).use(body))
            } catch (interruption: BlockInterruption) {
                interruption.emit(this)
                Result.failure(interruption)
            }
        }

        override fun onClose() {
            closeListeners.forEach { it.invoke() }
            closeDetached()
        }
    }

    private class BlockLabelResolverImpl(private val labelIndexes: Map<Label, Short>) :
        BlockLabelResolver,
        UnsafeCloseableScope() {

        override val Label.index: Short
            get() = checkNotNull(labelIndexes[this]) {
                "Unreferenced instruction label: $this"
            }
    }

    private class LabelImpl(
        private val state: State,
        private val scope: CloseableScope,
        val name: String,
        private val beforePlace: () -> Unit = {}
    ) : Label {

        override var isPlaced: Boolean = false
            get() = scope.notClosed { field }

        override fun place() {
            check(!isPlaced) {
                "Label is already placed"
            }

            scope.notClosed {
                beforePlace()
                state.nodes.add(LabelNode(this))
                isPlaced = true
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
            createVariable: (index: Short, symbol: String) -> V,
        ): V = block.notClosed {
            getAndIncrementChecking(block.state::variableCount) {
                "Reached the maximum number of variables"
            }

            val list = getList(block.state)
            val index = list.size.toShortChecking()
            val symbol = "$kind:${block.name}#${name}_$index"
            val variable = createVariable(index, symbol)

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
        ) { index, symbol ->
            ConstantVariable(index, name, symbol, value)
        }

        override fun <T> createInitialized(
            name: String,
            initialValue: Value<T>
        ): InitializedVariable<T> = createVariable(
            kind = VARIABLE_KIND_INITIALIZED,
            name = name,
            getList = State::initializeds
        ) { index, symbol ->
            InitializedVariable(index, name, symbol, initialValue)
        }

        override fun <T> createUninitialized(
            name: String,
            type: ValueType<T>
        ): UninitializedVariable<T> = createVariable(
            kind = VARIABLE_KIND_UNINITIALIZED,
            name = name,
            getList = State::uninitializeds
        ) { index, symbol ->
            UninitializedVariable(index, name, symbol, type)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Nodes
    ///////////////////////////////////////////////////////////////////////////

    private sealed interface Node {

        fun layout(compile: BinaryBuilder)

        fun emit(resolver: BlockLabelResolver, builder: Bytecode.Builder)
    }

    @JvmInline
    private value class InstructionNode(private val provider: PendingInstruction) : Node {

        override fun layout(compile: BinaryBuilder) = compile.incrementInstruction()

        override fun emit(resolver: BlockLabelResolver, builder: Bytecode.Builder) {
            builder.addInstruction(provider.run { resolver.resolve() })
        }
    }

    @JvmInline
    private value class LabelNode(private val label: LabelImpl) : Node {

        override fun layout(compile: BinaryBuilder) = compile.resolveLabel(label)

        override fun emit(resolver: BlockLabelResolver, builder: Bytecode.Builder) = Unit
    }

    ///////////////////////////////////////////////////////////////////////////
    // Compile
    ///////////////////////////////////////////////////////////////////////////

    private class BinaryBuilder(private val symbolBuilder: Symbols.Builder?) {

        private var nextInstructionId: Short = 0
        private val labelIndexes = mutableMapOf<Label, Short>()

        inline fun <V : Variable<*>, reified T> transformVariables(
            variables: List<V>,
            setSymbol: Symbols.Builder.(String) -> Unit,
            transform: (V) -> T
        ): Array<T> = Array(variables.size) { index ->
            val variable = variables[index]
            symbolBuilder?.setSymbol(variable.symbol)
            transform(variable)
        }

        fun incrementInstruction() {
            nextInstructionId++
        }

        fun resolveLabel(label: LabelImpl) {
            check(labelIndexes.put(label, nextInstructionId) == null) {
                "Label ${label.name} was already processed"
            }
        }

        fun labelResolver(): BlockLabelResolver = BlockLabelResolverImpl(labelIndexes.toMap())
    }

    fun toBinary(symbolBuilder: Symbols.Builder?): ShuttleBinary = notClosed {
        rootBlock.closeDetached()
        rootLabel.place()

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
            node.layout(binaryBuilder)
        }

        val labelResolver = binaryBuilder.labelResolver()

        val code = Bytecode.build {
            state.nodes.forEach { node ->
                node.emit(labelResolver, this)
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