package shuttle.client.compiler

import shuttle.ShuttleBinary
import shuttle.bytecode.Bytecode
import shuttle.bytecode.Symbols
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockInterruption
import shuttle.client.compiler.block.BlockScopeImpl
import shuttle.client.compiler.block.HasInstruction
import shuttle.client.compiler.block.InstructionResolver
import shuttle.client.compiler.block.Label
import shuttle.client.compiler.block.ReturnInterceptor
import shuttle.client.compiler.variable.ConstantVariable
import shuttle.client.compiler.variable.InitializedVariable
import shuttle.client.compiler.variable.UninitializedVariable
import shuttle.client.compiler.variable.Variable
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.client.dsl.BlockScope
import shuttle.closeable.CloseableScope
import shuttle.closeable.UnsafeCloseableScope
import shuttle.instruction.Instruction
import shuttle.toShortChecking
import shuttle.value.Value
import shuttle.value.ValueType
import kotlin.jvm.JvmInline

internal class Compilation<R : Any>(interceptor: ReturnInterceptor<R>) : UnsafeCloseableScope() {

    private val state = State()

    val rootLabel: Label
        field = LabelImpl(state, "${ROOT_BLOCK_NAME}_return", ::cleanupRoot)

    val rootBlock: Block<R>
        field = BlockImpl(state, ROOT_BLOCK_NAME, interceptor, rootLabel)

    private fun cleanupRoot() {
        rootBlock.closeDetached()
    }

    override fun onClose() {
        rootLabel.close()
        rootBlock.close()
    }

    ///////////////////////////////////////////////////////////////////////////
    // State
    ///////////////////////////////////////////////////////////////////////////

    private class State {
        val instructionNodes = mutableListOf<InstructionNode>()
        val labelIndexes = mutableMapOf<Label, Short>()
        val constants = mutableListOf<ConstantVariable<*>>()
        val initializeds = mutableListOf<InitializedVariable<*>>()
        val uninitializeds = mutableListOf<UninitializedVariable<*>>()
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
        CloseableScope() {

        private val labels = mutableListOf<LabelImpl>()
        private val closeListeners = mutableListOf<() -> Unit>()
        override val variables = VariableRegistryImpl(this)

        private var childBlock: BlockImpl<*>? = null
        private var childBlockCount = 0
        private var labelCount = 0

        override var closed: Boolean = false
            private set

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

        private fun addInstruction(instructionNode: InstructionNode): Unit = notClosed {
            check(state.instructionNodes.size <= Short.MAX_VALUE) {
                "Reached the maximum number of instructions"
            }

            closeDetached()
            state.instructionNodes.add(instructionNode)
        }

        override fun addInstruction(instruction: Instruction) =
            addInstruction(InstructionNode.Resolved(instruction))

        override fun addInstruction(delegate: HasInstruction) =
            addInstruction(InstructionNode.Resolved(delegate.instruction))

        override fun addInstruction(provider: InstructionResolver.() -> Instruction) =
            addInstruction(InstructionNode.Resolvable(provider))

        override fun label(name: String, place: Boolean): Label = notClosed {
            val label = LabelImpl(state, "${this.name}@${name}-${labelCount++}", ::closeDetached)

            if (place) {
                label.place()
            }

            labels.add(label)
            label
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

        override fun close() {
            closeDetached()
            closeListeners.onEach { it.invoke() }.clear()
            labels.onEach(AutoCloseable::close).clear()
            closed = true
        }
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
            val list = getList(block.state)

            val index = list.size.toShortChecking {
                "Reached the maximum number of variables ($kind)"
            }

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
    // Instructions
    ///////////////////////////////////////////////////////////////////////////

    private sealed interface InstructionNode {

        fun emit(resolver: InstructionResolver, builder: Bytecode.Builder)

        @JvmInline
        value class Resolved(private val instruction: Instruction) :
            InstructionNode {

            override fun emit(resolver: InstructionResolver, builder: Bytecode.Builder) {
                builder.addInstruction(instruction)
            }
        }

        @JvmInline
        value class Resolvable(private val provider: InstructionResolver.() -> Instruction) :
            InstructionNode {

            override fun emit(resolver: InstructionResolver, builder: Bytecode.Builder) {
                builder.addInstruction(provider(resolver))
            }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Label
    ///////////////////////////////////////////////////////////////////////////

    private class InstructionResolverImpl(private val labelIndexes: Map<Label, Short>) :
        InstructionResolver,
        UnsafeCloseableScope() {

        override val Label.index: Short
            get() = checkNotNull(labelIndexes[this]) {
                "Unreferenced instruction label: $this"
            }
    }

    private class LabelImpl(
        private val state: State,
        val name: String,
        private val beforePlace: () -> Unit
    ) : Label,
        UnsafeCloseableScope() {

        override var isPlaced: Boolean = false
            get() = notClosed { field }
            private set

        override fun place() = notClosed {
            check(!isPlaced) {
                "Label is already placed"
            }

            beforePlace()
            state.labelIndexes[this] = state.instructionNodes.size.toShortChecking()
            isPlaced = true
        }

        override fun toString(): String = name
    }

    ///////////////////////////////////////////////////////////////////////////
    // Compile
    ///////////////////////////////////////////////////////////////////////////

    private inline fun <V : Variable<*>, reified T> List<V>.transformVariables(
        builder: Symbols.Builder?,
        setSymbol: Symbols.Builder.(String) -> Unit,
        transform: (V) -> T
    ): Array<T> = Array(size) { index ->
        val variable = get(index)
        builder?.setSymbol(variable.symbol)
        transform(variable)
    }

    fun toBinary(symbolBuilder: Symbols.Builder?): ShuttleBinary = notClosed {
        val constants = state.constants.transformVariables(
            builder = symbolBuilder,
            setSymbol = Symbols.Builder::addConstant,
            transform = ConstantVariable<*>::value
        )

        val initializeds = state.initializeds.transformVariables(
            builder = symbolBuilder,
            setSymbol = Symbols.Builder::addInitialized,
            transform = InitializedVariable<*>::initialValue
        )

        val uninitializeds = state.uninitializeds.transformVariables(
            builder = symbolBuilder,
            setSymbol = Symbols.Builder::addUninitialized,
            transform = UninitializedVariable<*>::type
        )

        val code = Bytecode.build {
            InstructionResolverImpl(state.labelIndexes).use { resolver ->
                state.instructionNodes.forEach { node ->
                    node.emit(resolver, this)
                }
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