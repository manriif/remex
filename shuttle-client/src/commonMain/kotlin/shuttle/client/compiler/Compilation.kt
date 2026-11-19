package shuttle.client.compiler

import shuttle.adapter.Mapper
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockInterruption
import shuttle.client.compiler.block.BlockScopeImpl
import shuttle.client.compiler.block.ExitHandler
import shuttle.client.compiler.block.InstructionResolver
import shuttle.client.compiler.block.LambdaDefinition
import shuttle.client.compiler.block.NothingInterceptor
import shuttle.client.compiler.block.ReturnInterceptor
import shuttle.client.compiler.block.Task
import shuttle.client.compiler.block.suspends
import shuttle.client.compiler.variable.ConstantVariable
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.compiler.variable.Variable
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.client.dsl.BlockScope
import shuttle.internal.ShuttleBinary
import shuttle.internal.bytecode.Bytecode
import shuttle.internal.bytecode.Symbol
import shuttle.internal.bytecode.Symbols
import shuttle.internal.instruction.Instruction
import shuttle.internal.instruction.ToJumpInstruction
import shuttle.internal.session.ProgramLayouts
import shuttle.internal.toShortChecking
import shuttle.internal.value.Value
import shuttle.internal.value.ValueType
import shuttle.utils.closeable.CloseableScope
import shuttle.utils.closeable.UnsafeCloseableScope

internal class Compilation<R : Any>(
    interceptor: ReturnInterceptor<R>,
    private val composites: Map<Mapper<*, *>, Long>
) : UnsafeCloseableScope() {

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
        val literals = mutableMapOf<Value<*>, ConstantVariable<*>>()
        val locals = mutableListOf<LocalVariable<*>>()
        val lambdas = mutableListOf<LambdaDefinition>()
        val writing = mutableListOf<BlockImpl<*>>()
        var labelCount = 0
        var frame: SourceFrame? = null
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
        override var frame: SourceFrame? by state::frame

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

        override fun task(name: String, suspending: Boolean): Block<Nothing> {
            val task = Task(childName(name), suspending)
            return child(name, task, NothingInterceptor, returnLabel, null)
        }

        private fun addInstruction(instructionNode: InstructionNode): Unit = notClosed {
            check(state.instructionNodes.size <= Short.MAX_VALUE) {
                "Reached the maximum number of instructions"
            }

            closeDetached()
            state.instructionNodes.add(instructionNode)
        }

        override fun addInstruction(instruction: Instruction) {
            if (instruction.suspends) {
                task.checkSuspending {
                    "A lambda that is not suspend cannot suspend: ${instruction.toString(null)}"
                }
            }

            addInstruction(InstructionNode.Resolved(instruction, state.frame))
        }

        override fun addInstruction(provider: InstructionResolver.() -> Instruction) =
            addInstruction(InstructionNode.Resolvable(provider, state.frame))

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

        override fun define(lambda: Function<*>, name: String): Unit = notClosed {
            val variable = variables.createLocal(name, ValueType.OfLambda)
            val defined = label("${name}_defined")
            val definition = LambdaDefinition(lambda, variable, defined)

            addInstruction { ToJumpInstruction(definition.target.index) }
            defined.place()

            state.lambdas += definition
            addOnCloseListener { state.lambdas -= definition }
        }

        override fun definition(lambda: Function<*>): LambdaDefinition? =
            state.lambdas.lastOrNull { it.lambda === lambda }

        override fun jump(label: Label): Unit = notClosed {
            val owner = when (label) {
                is LabelImpl -> label.owner
            }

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

        // An interruption is written in the frames it left, like a Throw inside a function writing
        // statements, then the frames of the block come back.
        override fun <T> scoped(body: BlockScope<R>.() -> T): Result<T> = notClosed {
            val entered = frame
            state.writing += this

            try {
                val scope = BlockScopeImpl(this, interceptor, returnLabel) { state.writing.last() }
                Result.success(scope.use(body))
            } catch (interruption: BlockInterruption) {
                frame = interruption.frame
                interruption.emit(this)
                Result.failure(interruption)
            } finally {
                frame = entered
                // Not removeLast, a Java 21 member of List that Android lacks before API 35.
                state.writing.removeAt(state.writing.lastIndex)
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
            value: Value<T>
        ): ConstantVariable<T> = createVariable(
            limitMessage = "Reached the maximum number of constants",
            getList = State::constants
        ) { index ->
            ConstantVariable(index, name, block.name, value)
        }

        @Suppress("UNCHECKED_CAST")
        override fun <T : Any> literal(value: Value<T>): ConstantVariable<T> {
            return block.state.literals.getOrPut(value) {
                createConstant(value.toString(), value)
            } as ConstantVariable<T>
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

        // The frames of the statement adding the instruction.
        val frame: SourceFrame?

        fun resolve(resolver: InstructionResolver): Instruction

        class Resolved(
            private val instruction: Instruction,
            override val frame: SourceFrame?
        ) : InstructionNode {

            override fun resolve(resolver: InstructionResolver): Instruction = instruction
        }

        class Resolvable(
            private val provider: InstructionResolver.() -> Instruction,
            override val frame: SourceFrame?
        ) : InstructionNode {

            override fun resolve(resolver: InstructionResolver): Instruction = provider(resolver)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Label
    ///////////////////////////////////////////////////////////////////////////

    private class InstructionResolverImpl(
        private val composites: Map<Mapper<*, *>, Long>
    ) : InstructionResolver,
        UnsafeCloseableScope() {

        override val Label.index: Short
            get() {
                val index = when (this) {
                    is LabelImpl -> instructionIndex
                }

                return checkNotNull(index) { "Unplaced instruction label: $this" }
            }

        override val Mapper<*, *>.compositeKey: Long
            get() = checkNotNull(composites[this]) {
                "No service of the client declares the composite of $this"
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

    private fun InstructionResolver.optimize() {
        for (index in state.instructionNodes.indices.reversed()) {
            val instruction = state.instructionNodes[index].resolve(this)

            if (instruction !is ToJumpInstruction || instruction.index.toInt() != index + 1) {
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

    fun toBinary(
        symbolBuilder: Symbols.Builder,
        layouts: ProgramLayouts
    ): ShuttleBinary = notClosed {
        val code = Bytecode.build {
            InstructionResolverImpl(composites).use { resolver ->
                resolver.optimize()

                state.instructionNodes.forEach { node ->
                    addInstruction(node.resolve(resolver))
                }
            }
        }

        val constants = state.constants.map { variable ->
            symbolBuilder.addConstant(Symbol(variable.name, variable.scope))
            variable.value
        }

        val locals = state.locals.map { variable ->
            symbolBuilder.addLocal(Symbol(variable.name, variable.scope))
            variable.type
        }

        state.placedLabels.forEach { label ->
            symbolBuilder.addInstruction(
                label.instructionIndex!!.toInt(),
                Symbol(label.name, label.owner?.name.orEmpty())
            )
        }

        return ShuttleBinary(
            code = code,
            constants = constants,
            locals = locals,
            layouts = layouts
        )
    }

    // The frames each instruction was written in, by index once compiled.
    fun frames(): List<SourceFrame?> = notClosed { state.instructionNodes.map { it.frame } }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    private companion object {

        const val ROOT_BLOCK_NAME = "<root>"
    }
}