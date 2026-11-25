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
import shuttle.client.toShortChecking
import shuttle.internal.ShuttleBinary
import shuttle.internal.bytecode.Bytecode
import shuttle.internal.bytecode.Symbol
import shuttle.internal.bytecode.Symbols
import shuttle.internal.instruction.CompareJumpInstruction
import shuttle.internal.instruction.Comparison
import shuttle.internal.instruction.ConstantLoadVariableInstruction
import shuttle.internal.instruction.DecArithmeticOperationInstruction
import shuttle.internal.instruction.DropStackInstruction
import shuttle.internal.instruction.DupStackInstruction
import shuttle.internal.instruction.EqComparisonOperationInstruction
import shuttle.internal.instruction.GtComparisonOperationInstruction
import shuttle.internal.instruction.GteComparisonOperationInstruction
import shuttle.internal.instruction.IfFalseJumpInstruction
import shuttle.internal.instruction.IfNotNullJumpInstruction
import shuttle.internal.instruction.IfNullJumpInstruction
import shuttle.internal.instruction.IfTrueJumpInstruction
import shuttle.internal.instruction.IncArithmeticOperationInstruction
import shuttle.internal.instruction.Instruction
import shuttle.internal.instruction.IsNotNullComparisonOperationInstruction
import shuttle.internal.instruction.IsNullComparisonOperationInstruction
import shuttle.internal.instruction.JumpInstruction
import shuttle.internal.instruction.LocalDecVariableInstruction
import shuttle.internal.instruction.LocalDeclareVariableInstruction
import shuttle.internal.instruction.LocalIncVariableInstruction
import shuttle.internal.instruction.LocalLoadVariableInstruction
import shuttle.internal.instruction.LocalPullVariableInstruction
import shuttle.internal.instruction.LocalPushVariableInstruction
import shuttle.internal.instruction.LocalStoreVariableInstruction
import shuttle.internal.instruction.LtComparisonOperationInstruction
import shuttle.internal.instruction.LteComparisonOperationInstruction
import shuttle.internal.instruction.NeqComparisonOperationInstruction
import shuttle.internal.instruction.NextStreamInstruction
import shuttle.internal.instruction.NotLogicalOperationInstruction
import shuttle.internal.instruction.NullLiteralInstruction
import shuttle.internal.instruction.PullLocalStreamInstruction
import shuttle.internal.instruction.PullStreamInstruction
import shuttle.internal.instruction.ToJumpInstruction
import shuttle.internal.session.ProgramLayouts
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

    // Records the labels the instructions use, the only places a jump lands on.
    private class InstructionResolverImpl(
        private val composites: Map<Mapper<*, *>, Long>
    ) : InstructionResolver,
        UnsafeCloseableScope() {

        val used = mutableSetOf<LabelImpl>()

        override val Label.index: Short
            get() {
                val label = when (this) {
                    is LabelImpl -> this
                }

                used += label
                return checkNotNull(label.instructionIndex) { "Unplaced instruction label: $this" }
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

    // One pass over the instructions. Each one joins those kept, whose end then folds into fewer
    // instructions while it can. An instruction a jump lands on stays the first of what it folds
    // into, and the labels move with the instructions they land on.
    private fun InstructionResolverImpl.optimize() {
        val nodes = state.instructionNodes
        val instructions = nodes.map { it.resolve(this) }
        val targets = BooleanArray(nodes.size + 1)

        used.forEach { label -> targets[label.instructionIndex!!.toInt()] = true }

        val locals = LocalUses(state.locals.size, instructions)
        val kept = ArrayList<Kept>(nodes.size)
        val moved = IntArray(nodes.size + 1)

        for (index in nodes.indices) {
            moved[index] = kept.size
            val instruction = instructions[index]

            // A jump to the next instruction does nothing.
            if (instruction is ToJumpInstruction && instruction.index.toInt() == index + 1) {
                continue
            }

            kept += Kept(nodes[index], instruction, targets[index])
            var folding = true

            while (folding) {
                folding = fold(kept, locals)
            }
        }

        moved[nodes.size] = kept.size

        state.placedLabels.forEach { label ->
            label.instructionIndex = moved[label.instructionIndex!!.toInt()].toShort()
        }

        nodes.clear()
        kept.mapTo(nodes) { it.node }
    }

    // Folds the last instructions kept, those after the first of them reached by no jump.
    private fun InstructionResolverImpl.fold(kept: MutableList<Kept>, locals: LocalUses): Boolean {
        val last = kept.last()
        val instruction = last.instruction

        // A value stored to a local that nothing reads is dropped.
        if (instruction is LocalStoreVariableInstruction && locals.unread(instruction.index)) {
            kept[kept.lastIndex] = replaced(last, last.node.frame) { DropStackInstruction }
            return true
        }

        if (last.target || kept.size < 2) {
            return false
        }

        val previous = kept[kept.lastIndex - 1]
        val first = kept.getOrNull(kept.lastIndex - 2)?.takeUnless { previous.target }

        val tripled = first?.let { tripled(it, previous, last) }

        if (tripled != null) {
            repeat(2) { kept.removeAt(kept.lastIndex) }
            kept[kept.lastIndex] = tripled
            return true
        }

        val paired = paired(previous, last, locals) ?: return false

        repeat(2) { kept.removeAt(kept.lastIndex) }
        kept += paired
        return true
    }

    // A local loaded, stepped and stored back is stepped in place.
    private fun InstructionResolver.tripled(first: Kept, second: Kept, third: Kept): Kept? {
        val load = first.instruction as? LocalLoadVariableInstruction ?: return null
        val store = third.instruction as? LocalStoreVariableInstruction ?: return null

        if (load.index != store.index) {
            return null
        }

        return when (second.instruction) {
            IncArithmeticOperationInstruction -> replaced(first, second.node.frame) {
                LocalIncVariableInstruction(load.index)
            }

            DecArithmeticOperationInstruction -> replaced(first, second.node.frame) {
                LocalDecVariableInstruction(load.index)
            }

            else -> null
        }
    }

    // The instructions replacing two, none when they cancel out, null when they do not fold.
    private fun InstructionResolver.paired(
        previous: Kept,
        last: Kept,
        locals: LocalUses
    ): List<Kept>? {
        val first = previous.instruction
        val second = last.instruction
        val comparison = first.comparison
        val frame = previous.node.frame

        return when {
            comparison != null && second is NotLogicalOperationInstruction ->
                listOf(replaced(previous, frame) { comparison.negated.instruction })

            comparison != null && second is IfTrueJumpInstruction -> listOf(
                replaced(previous, frame) { CompareJumpInstruction(comparison, last.index(this)) }
            )

            comparison != null && second is IfFalseJumpInstruction -> listOf(
                replaced(previous, frame) {
                    CompareJumpInstruction(comparison.negated, last.index(this))
                }
            )

            first is NotLogicalOperationInstruction && second is IfTrueJumpInstruction ->
                listOf(replaced(previous, frame) { IfFalseJumpInstruction(last.index(this)) })

            first is NotLogicalOperationInstruction && second is IfFalseJumpInstruction ->
                listOf(replaced(previous, frame) { IfTrueJumpInstruction(last.index(this)) })

            first is IsNullComparisonOperationInstruction && second is IfTrueJumpInstruction ||
                    first is IsNotNullComparisonOperationInstruction &&
                    second is IfFalseJumpInstruction ->
                listOf(replaced(previous, frame) { IfNullJumpInstruction(last.index(this)) })

            first is IsNullComparisonOperationInstruction && second is IfFalseJumpInstruction ||
                    first is IsNotNullComparisonOperationInstruction &&
                    second is IfTrueJumpInstruction ->
                listOf(replaced(previous, frame) { IfNotNullJumpInstruction(last.index(this)) })

            first is LocalLoadVariableInstruction && second is PullStreamInstruction -> listOf(
                replaced(previous, last.node.frame) {
                    PullLocalStreamInstruction(first.index, second.field)
                }
            )

            // A temporary read once, right after its only store, stays on the stack.
            first is LocalStoreVariableInstruction && second is LocalLoadVariableInstruction &&
                    first.index == second.index && locals.single(first.index) -> emptyList()

            // A value pushed only to be dropped.
            second is DropStackInstruction && first.pushesOnly -> emptyList()

            else -> null
        }
    }

    // An instruction the optimization keeps, and whether a jump lands on it.
    private class Kept(
        val node: InstructionNode,
        val instruction: Instruction,
        val target: Boolean
    ) {

        // The target of the jump, resolved once the labels moved.
        fun index(resolver: InstructionResolver): Short =
            (node.resolve(resolver) as JumpInstruction).index
    }

    // The instruction replacing a sequence, where its first instruction was, with the frames of
    // the instruction that may fail.
    private fun InstructionResolver.replaced(
        first: Kept,
        frame: SourceFrame?,
        provider: InstructionResolver.() -> Instruction
    ): Kept = Kept(InstructionNode.Resolvable(provider, frame), provider(), first.target)

    // How the program uses each local. A local some instruction uses in another way than a plain
    // load or store is pinned: its stores stay.
    private class LocalUses(count: Int, instructions: List<Instruction>) {

        private val reads = IntArray(count)
        private val writes = IntArray(count)
        private val pinned = BooleanArray(count)

        init {
            instructions.forEach { instruction ->
                when (instruction) {
                    is LocalLoadVariableInstruction -> reads[instruction.index.toInt()]++
                    is LocalStoreVariableInstruction -> writes[instruction.index.toInt()]++
                    is LocalDeclareVariableInstruction -> pin(instruction.index)
                    is LocalPullVariableInstruction -> pin(instruction.index)
                    is LocalPushVariableInstruction -> pin(instruction.index)
                    is LocalIncVariableInstruction -> pin(instruction.index)
                    is LocalDecVariableInstruction -> pin(instruction.index)
                    is PullLocalStreamInstruction -> pin(instruction.local)

                    is NextStreamInstruction -> {
                        pin(instruction.collection)
                        pin(instruction.element)
                    }

                    else -> Unit
                }
            }
        }

        // Stored once and read once.
        fun single(index: Short): Boolean =
            !pinned[index.toInt()] && reads[index.toInt()] == 1 && writes[index.toInt()] == 1

        fun unread(index: Short): Boolean = !pinned[index.toInt()] && reads[index.toInt()] == 0

        private fun pin(index: Short) {
            pinned[index.toInt()] = true
        }
    }

    fun toBinary(layouts: ProgramLayouts): ShuttleBinary = notClosed {
        val code = Bytecode.build {
            InstructionResolverImpl(composites).use { resolver ->
                resolver.optimize()

                state.instructionNodes.forEach { node ->
                    addInstruction(node.resolve(resolver))
                }
            }
        }

        return ShuttleBinary(
            code = code,
            constants = state.constants.map { it.value },
            locals = state.locals.map { it.type },
            layouts = layouts
        )
    }

    // The names of the labels, the constants and the locals, which the listing of a program shows.
    fun symbols(): Symbols = notClosed {
        Symbols(
            instructions = state.placedLabels.groupBy(
                keySelector = { it.instructionIndex!!.toInt() },
                valueTransform = { Symbol(it.name, it.owner?.name.orEmpty()) }
            ),
            constants = state.constants.map { Symbol(it.name, it.scope) },
            locals = state.locals.map { Symbol(it.name, it.scope) }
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

///////////////////////////////////////////////////////////////////////////
// Optimization
///////////////////////////////////////////////////////////////////////////

private val Instruction.comparison: Comparison?
    get() = when (this) {
        EqComparisonOperationInstruction -> Equal
        NeqComparisonOperationInstruction -> NotEqual
        LtComparisonOperationInstruction -> Less
        LteComparisonOperationInstruction -> LessOrEqual
        GtComparisonOperationInstruction -> Greater
        GteComparisonOperationInstruction -> GreaterOrEqual
        else -> null
    }

private val Comparison.instruction: Instruction
    get() = when (this) {
        Equal -> EqComparisonOperationInstruction
        NotEqual -> NeqComparisonOperationInstruction
        Less -> LtComparisonOperationInstruction
        LessOrEqual -> LteComparisonOperationInstruction
        Greater -> GtComparisonOperationInstruction
        GreaterOrEqual -> GteComparisonOperationInstruction
    }

// The server orders values through one compareTo, so the opposite is exact, NaN included.
private val Comparison.negated: Comparison
    get() = when (this) {
        Equal -> NotEqual
        NotEqual -> Equal
        Less -> GreaterOrEqual
        LessOrEqual -> Greater
        Greater -> LessOrEqual
        GreaterOrEqual -> Less
    }

// Pushes a value and does nothing else.
private val Instruction.pushesOnly: Boolean
    get() = this is LocalLoadVariableInstruction ||
            this is ConstantLoadVariableInstruction ||
            this == NullLiteralInstruction ||
            this == DupStackInstruction
