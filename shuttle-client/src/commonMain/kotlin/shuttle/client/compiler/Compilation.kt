package shuttle.client.compiler

import shuttle.ShuttleBinary
import shuttle.bytecode.Bytecode
import shuttle.bytecode.Symbol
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
import shuttle.client.compiler.literal.quoted
import shuttle.client.compiler.variable.ConstantVariable
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.compiler.variable.Variable
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.client.dsl.BlockScope
import shuttle.utils.closeable.CloseableScope
import shuttle.utils.closeable.UnsafeCloseableScope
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
        field = LabelImpl("return", state, rootTask, null, ::cleanupRoot)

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
        val placedLabels = mutableListOf<LabelImpl>()
        val constants = mutableListOf<ConstantVariable<*>>()
        val stringLiterals = mutableMapOf<String, ConstantVariable<String>>()
        val locals = mutableListOf<LocalVariable<*>>()
        val writing = mutableListOf<BlockImpl<*>>()
        var labelCount = 0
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
                name = "${name}_${state.labelCount++}",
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

        override fun scoped(body: BlockScope<R>.() -> Unit) {
            val _ = scoped<Unit>(body)
        }

        override fun <T> scoped(body: BlockScope<R>.() -> T): Result<T> = notClosed {
            state.writing += this

            try {
                val scope = BlockScopeImpl(this, interceptor, returnLabel) { state.writing.last() }
                Result.success(scope.use(body))
            } catch (interruption: BlockInterruption) {
                interruption.emit(this)
                Result.failure(interruption)
            } finally {
                state.writing.removeLast()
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
            limitMessage: String,
            getList: State.() -> MutableList<in V>,
            createVariable: (index: Short) -> V,
        ): V = block.notClosed {
            val list = getList(block.state)
            val index = list.size.toShortChecking { limitMessage }

            val variable = createVariable(index)

            list.add(variable)
            return variable
        }

        override fun <T : Any> createConstant(
            name: String,
            value: Value.Builtin<T>
        ): ConstantVariable<T> = createVariable(
            limitMessage = "Reached the maximum number of constants",
            getList = State::constants
        ) { index ->
            ConstantVariable(index, name, block.name, value)
        }

        override fun stringLiteral(value: String): ConstantVariable<String> =
            block.state.stringLiterals.getOrPut(value) {
                createConstant(value.quoted(), ValueType.OfString.toValue(value))
            }

        override fun <T> createLocal(
            name: String,
            type: ValueType<T>,
            temporary: Boolean
        ): LocalVariable<T> = createVariable(
            limitMessage = "Reached the maximum number of locals",
            getList = State::locals
        ) { index ->
            LocalVariable(index, name, block.name, type, temporary)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Instructions
    ///////////////////////////////////////////////////////////////////////////

    private sealed interface InstructionNode {

        fun resolve(resolver: InstructionResolver): Instruction

        @JvmInline
        value class Resolved(private val instruction: Instruction) :
            InstructionNode {

            override fun resolve(resolver: InstructionResolver): Instruction = instruction
        }

        @JvmInline
        value class Resolvable(private val provider: InstructionResolver.() -> Instruction) :
            InstructionNode {

            override fun resolve(resolver: InstructionResolver): Instruction = provider(resolver)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Label
    ///////////////////////////////////////////////////////////////////////////

    private class InstructionResolverImpl : InstructionResolver, UnsafeCloseableScope() {

        override val Label.index: Short
            get() = checkNotNull((this as LabelImpl).instructionIndex) {
                "Unplaced instruction label: $this"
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

        var instructionIndex: Short? = null

        override val isPlaced: Boolean
            get() = notClosed { instructionIndex != null }

        override fun place() = notClosed {
            check(!isPlaced) {
                "Label is already placed"
            }

            beforePlace()
            instructionIndex = state.instructionNodes.size.toShortChecking()
            state.placedLabels += this
        }

        override fun toString(): String = name
    }

    ///////////////////////////////////////////////////////////////////////////
    // Compile
    ///////////////////////////////////////////////////////////////////////////

    private inline fun <V : Variable<*>, reified T> List<V>.toArray(
        builder: Symbols.Builder,
        setSymbol: Symbols.Builder.(Symbol) -> Unit,
        transform: (V) -> T
    ): Array<T> = Array(size) { index ->
        val variable = get(index)
        builder.setSymbol(Symbol(variable.name, variable.scope))
        transform(variable)
    }

    private fun optimize() = InstructionResolverImpl().use { resolver ->
        for (index in state.instructionNodes.indices.reversed()) {
            val instruction = state.instructionNodes[index].resolve(resolver)

            if (instruction !is ToJumpInstruction
                || instruction.instructionIndex.toInt() != index + 1
            ) {
                continue
            }

            state.instructionNodes.removeAt(index)

            state.placedLabels.forEach { label ->
                if (label.instructionIndex!! > index) {
                    label.instructionIndex = (label.instructionIndex!! - 1).toShort()
                }
            }
        }
    }

    fun toBinary(symbolBuilder: Symbols.Builder): ShuttleBinary = notClosed {
        optimize()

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

        state.placedLabels.forEach { label ->
            symbolBuilder.addInstruction(
                label.instructionIndex!!.toInt(),
                Symbol(label.name, label.owner?.name.orEmpty())
            )
        }

        val code = Bytecode.build {
            InstructionResolverImpl().use { resolver ->
                state.instructionNodes.forEach { node ->
                    addInstruction(node.resolve(resolver))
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
    }
}