package shuttle.client.compiler

import shuttle.ShuttleBinary
import shuttle.bytecode.Bytecode
import shuttle.bytecode.Symbols
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockInterruption
import shuttle.client.compiler.block.BlockScopeImpl
import shuttle.client.compiler.block.ExitHandler
import shuttle.client.compiler.block.HasInstruction
import shuttle.client.compiler.block.InstructionResolver
import shuttle.client.compiler.block.Label
import shuttle.client.compiler.block.ReturnInterceptor
import shuttle.client.compiler.block.Task
import shuttle.client.compiler.variable.ConstantVariable
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.compiler.variable.Variable
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.client.dsl.BlockScope
import shuttle.closeable.CloseableScope
import shuttle.closeable.UnsafeCloseableScope
import shuttle.instruction.Instruction
import shuttle.instruction.ToJumpInstruction
import shuttle.toShortChecking
import shuttle.value.Value
import shuttle.value.ValueType
import kotlin.jvm.JvmInline

internal class Compilation<R : Any>(interceptor: ReturnInterceptor<R>) : UnsafeCloseableScope() {

    private val state = State()
    private val rootTask = Task(ROOT_BLOCK_NAME)

    val rootLabel: Label
        field = LabelImpl("${ROOT_BLOCK_NAME}_return", state, rootTask, null, ::cleanupRoot)

    val rootBlock: Block<R>
        field = BlockImpl(ROOT_BLOCK_NAME, state, rootTask, interceptor, rootLabel, null, null)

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
        val stringLiterals = mutableMapOf<String, ConstantVariable<String>>()
        val locals = mutableListOf<LocalVariable<*>>()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Block
    ///////////////////////////////////////////////////////////////////////////

    private class BlockImpl<R : Any>(
        override val name: String,
        val state: State,
        override val task: Task,
        private val interceptor: ReturnInterceptor<R>,
        private val returnLabel: Label,
        private val parent: BlockImpl<*>?,
        private val exitHandler: ExitHandler?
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

        private fun childName(name: String): String =
            "${this.name}.${name}-${childBlockCount++}"

        private fun <E : Any> child(
            name: String,
            task: Task?,
            interceptor: ReturnInterceptor<E>,
            returnLabel: Label,
            exitHandler: ExitHandler?
        ): Block<E> = notClosed {
            closeDetached()

            val childName = childName(name)

            val childBlock = BlockImpl(
                name = childName,
                state = state,
                task = task ?: Task(childName),
                interceptor = interceptor,
                returnLabel = returnLabel,
                parent = this,
                exitHandler = exitHandler
            )

            this@BlockImpl.childBlock = childBlock
            return childBlock
        }

        override fun <E : Any> child(
            name: String,
            interceptor: ReturnInterceptor<E>,
            returnLabel: Label
        ): Block<E> = child(name, task, interceptor, returnLabel, null)

        override fun child(name: String, exitHandler: ExitHandler?): Block<R> =
            child(name, task, interceptor, returnLabel, exitHandler)

        override fun task(name: String): Block<R> =
            child(name, null, interceptor, returnLabel, null)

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
            val label = LabelImpl(
                name = "${this.name}@${name}-${labelCount++}",
                state = state,
                task = task,
                owner = this,
                beforePlace = ::closeDetached
            )

            if (place) {
                label.place()
            }

            labels.add(label)
            label
        }

        override fun jump(label: Label): Unit = notClosed {
            val owner = (label as LabelImpl).owner

            val handlers = generateSequence<BlockImpl<*>>(this) { it.parent }
                .takeWhile { it !== owner }
                .mapNotNull { it.exitHandler }
                .toList()

            fun exit(index: Int, block: Block<*>) {
                when (val handler = handlers.getOrNull(index)) {
                    null -> block.addInstruction { ToJumpInstruction(label.index) }
                    else -> handler.exit(block) { exit(index + 1, it) }
                }
            }

            exit(0, this)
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

        override fun <T : Any> createConstant(
            name: String,
            value: Value.Builtin<T>
        ): ConstantVariable<T> = createVariable(
            kind = VARIABLE_KIND_CONSTANT,
            name = name,
            getList = State::constants
        ) { index, symbol ->
            ConstantVariable(index, name, symbol, value)
        }

        override fun stringLiteral(value: String): ConstantVariable<String> =
            block.state.stringLiterals.getOrPut(value) {
                createConstant("literal", ValueType.OfString.toValue(value))
            }

        override fun <T> createLocal(
            name: String,
            type: ValueType<T>
        ): LocalVariable<T> = createVariable(
            kind = VARIABLE_KIND_LOCAL,
            name = name,
            getList = State::locals
        ) { index, symbol ->
            LocalVariable(index, name, symbol, type)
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
        val name: String,
        private val state: State,
        override val task: Task,
        val owner: BlockImpl<*>?,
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

    private inline fun <V : Variable<*>, reified T> List<V>.toArray(
        builder: Symbols.Builder?,
        setSymbol: Symbols.Builder.(String) -> Unit,
        transform: (V) -> T
    ): Array<T> = Array(size) { index ->
        val variable = get(index)
        builder?.setSymbol(variable.symbol)
        transform(variable)
    }

    fun toBinary(symbolBuilder: Symbols.Builder?): ShuttleBinary = notClosed {
        val constants = state.constants.toArray(
            builder = symbolBuilder,
            setSymbol = Symbols.Builder::addConstant,
            transform = ConstantVariable<*>::value
        )

        val locals = state.locals.toArray(
            builder = symbolBuilder,
            setSymbol = Symbols.Builder::addLocal,
            transform = LocalVariable<*>::type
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
            locals = locals
        )
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    private companion object {

        const val ROOT_BLOCK_NAME = "<root>"

        const val VARIABLE_KIND_CONSTANT = 'C'
        const val VARIABLE_KIND_LOCAL = 'L'
    }
}