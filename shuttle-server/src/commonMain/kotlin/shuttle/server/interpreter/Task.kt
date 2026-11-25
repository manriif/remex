package shuttle.server.interpreter

import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import shuttle.LimitExceededException
import shuttle.internal.instruction.AbortRuntimeInstruction
import shuttle.internal.instruction.AddAllListInstruction
import shuttle.internal.instruction.AddArithmeticOperationInstruction
import shuttle.internal.instruction.AddListInstruction
import shuttle.internal.instruction.AddSetInstruction
import shuttle.internal.instruction.AndBitwiseOperationInstruction
import shuttle.internal.instruction.AndLogicalOperationInstruction
import shuttle.internal.instruction.AwaitTaskInstruction
import shuttle.internal.instruction.AwaitTimeoutTaskInstruction
import shuttle.internal.instruction.BufferStreamInstruction
import shuttle.internal.instruction.ByteConversionInstruction
import shuttle.internal.instruction.BytesListInstruction
import shuttle.internal.instruction.CallInstruction
import shuttle.internal.instruction.CancelTaskInstruction
import shuttle.internal.instruction.CaseSealedInstruction
import shuttle.internal.instruction.CastExceptionInstruction
import shuttle.internal.instruction.CatchEnterExceptionInstruction
import shuttle.internal.instruction.CatchLeaveExceptionInstruction
import shuttle.internal.instruction.CauseExceptionInstruction
import shuttle.internal.instruction.CharConversionInstruction
import shuttle.internal.instruction.CharsStringListInstruction
import shuttle.internal.instruction.CheckExceptionInstruction
import shuttle.internal.instruction.ChunkedListInstruction
import shuttle.internal.instruction.ClearListInstruction
import shuttle.internal.instruction.CloseResourceInstruction
import shuttle.internal.instruction.CloseStreamInstruction
import shuttle.internal.instruction.CompareJumpInstruction
import shuttle.internal.instruction.Comparison
import shuttle.internal.instruction.CompositeComparisonOperationInstruction
import shuttle.internal.instruction.CompositeStringConversionInstruction
import shuttle.internal.instruction.ConstantLoadVariableInstruction
import shuttle.internal.instruction.ContainsAllListInstruction
import shuttle.internal.instruction.ContainsComparisonOperationInstruction
import shuttle.internal.instruction.ContainsKeyMapInstruction
import shuttle.internal.instruction.ContainsListInstruction
import shuttle.internal.instruction.ContainsStringOperationInstruction
import shuttle.internal.instruction.ContainsUntilComparisonOperationInstruction
import shuttle.internal.instruction.ContainsValueMapInstruction
import shuttle.internal.instruction.ConversionInstruction
import shuttle.internal.instruction.CopyListInstruction
import shuttle.internal.instruction.CopyMapInstruction
import shuttle.internal.instruction.CreateByteArrayInstruction
import shuttle.internal.instruction.CreateExceptionInstruction
import shuttle.internal.instruction.CreateLambdaInstruction
import shuttle.internal.instruction.CreateListInstruction
import shuttle.internal.instruction.CreateMapInstruction
import shuttle.internal.instruction.CreateMutexInstruction
import shuttle.internal.instruction.CreateSealedInstruction
import shuttle.internal.instruction.DecArithmeticOperationInstruction
import shuttle.internal.instruction.DelayDurationTimeInstruction
import shuttle.internal.instruction.DelayTimeInstruction
import shuttle.internal.instruction.DistinctByListInstruction
import shuttle.internal.instruction.DivArithmeticOperationInstruction
import shuttle.internal.instruction.DoubleConversionInstruction
import shuttle.internal.instruction.DropLastListInstruction
import shuttle.internal.instruction.DropListInstruction
import shuttle.internal.instruction.DropStackInstruction
import shuttle.internal.instruction.DupStackInstruction
import shuttle.internal.instruction.EchoRuntimeInstruction
import shuttle.internal.instruction.ElapsedTimeInstruction
import shuttle.internal.instruction.EmitStreamInstruction
import shuttle.internal.instruction.EndTaskInstruction
import shuttle.internal.instruction.EndsWithStringOperationInstruction
import shuttle.internal.instruction.EntriesMapInstruction
import shuttle.internal.instruction.EqComparisonOperationInstruction
import shuttle.internal.instruction.EqualsListInstruction
import shuttle.internal.instruction.ExceptionInstruction
import shuttle.internal.instruction.FillListInstruction
import shuttle.internal.instruction.FirstListInstruction
import shuttle.internal.instruction.FirstOrNullListInstruction
import shuttle.internal.instruction.FloatConversionInstruction
import shuttle.internal.instruction.GetMapInstruction
import shuttle.internal.instruction.GetOperationInstruction
import shuttle.internal.instruction.GetOrNullListInstruction
import shuttle.internal.instruction.GtComparisonOperationInstruction
import shuttle.internal.instruction.GteComparisonOperationInstruction
import shuttle.internal.instruction.IfFalseJumpInstruction
import shuttle.internal.instruction.IfNotNullJumpInstruction
import shuttle.internal.instruction.IfNullJumpInstruction
import shuttle.internal.instruction.IfTrueJumpInstruction
import shuttle.internal.instruction.ImportCallbackLambdaInstruction
import shuttle.internal.instruction.ImportCollectorStreamInstruction
import shuttle.internal.instruction.ImportNestedStreamInstruction
import shuttle.internal.instruction.ImportStreamInstruction
import shuttle.internal.instruction.IncArithmeticOperationInstruction
import shuttle.internal.instruction.IndexOfListInstruction
import shuttle.internal.instruction.InsertAllListInstruction
import shuttle.internal.instruction.InsertListInstruction
import shuttle.internal.instruction.Instruction
import shuttle.internal.instruction.IntConversionInstruction
import shuttle.internal.instruction.IntersectListInstruction
import shuttle.internal.instruction.IsActiveTaskInstruction
import shuttle.internal.instruction.IsCancelledTaskInstruction
import shuttle.internal.instruction.IsCompletedTaskInstruction
import shuttle.internal.instruction.IsNotNullComparisonOperationInstruction
import shuttle.internal.instruction.IsNullComparisonOperationInstruction
import shuttle.internal.instruction.JoinTaskInstruction
import shuttle.internal.instruction.JumpInstruction
import shuttle.internal.instruction.KeysMapInstruction
import shuttle.internal.instruction.LambdaInstruction
import shuttle.internal.instruction.LastIndexOfListInstruction
import shuttle.internal.instruction.LastListInstruction
import shuttle.internal.instruction.LastOrNullListInstruction
import shuttle.internal.instruction.LaunchTaskInstruction
import shuttle.internal.instruction.LinesStringListInstruction
import shuttle.internal.instruction.ListInstruction
import shuttle.internal.instruction.LiteralInstruction
import shuttle.internal.instruction.LocalDecVariableInstruction
import shuttle.internal.instruction.LocalDeclareVariableInstruction
import shuttle.internal.instruction.LocalIncVariableInstruction
import shuttle.internal.instruction.LocalLoadVariableInstruction
import shuttle.internal.instruction.LocalPullVariableInstruction
import shuttle.internal.instruction.LocalPushVariableInstruction
import shuttle.internal.instruction.LocalStoreVariableInstruction
import shuttle.internal.instruction.LockMutexInstruction
import shuttle.internal.instruction.LongConversionInstruction
import shuttle.internal.instruction.LtComparisonOperationInstruction
import shuttle.internal.instruction.LteComparisonOperationInstruction
import shuttle.internal.instruction.MapInstruction
import shuttle.internal.instruction.MarkTimeInstruction
import shuttle.internal.instruction.MaxIndexListInstruction
import shuttle.internal.instruction.MessageExceptionInstruction
import shuttle.internal.instruction.MinIndexListInstruction
import shuttle.internal.instruction.MinusElementListInstruction
import shuttle.internal.instruction.MinusKeyMapInstruction
import shuttle.internal.instruction.MinusKeysMapInstruction
import shuttle.internal.instruction.MinusListInstruction
import shuttle.internal.instruction.MulArithmeticOperationInstruction
import shuttle.internal.instruction.MutexInstruction
import shuttle.internal.instruction.NegArithmeticOperationInstruction
import shuttle.internal.instruction.NeqComparisonOperationInstruction
import shuttle.internal.instruction.NextStreamInstruction
import shuttle.internal.instruction.NotBitwiseOperationInstruction
import shuttle.internal.instruction.NotLogicalOperationInstruction
import shuttle.internal.instruction.NullLiteralInstruction
import shuttle.internal.instruction.OpenStreamInstruction
import shuttle.internal.instruction.OperationInstruction
import shuttle.internal.instruction.OrBitwiseOperationInstruction
import shuttle.internal.instruction.OrLogicalOperationInstruction
import shuttle.internal.instruction.PlusElementListInstruction
import shuttle.internal.instruction.PlusEntryMapInstruction
import shuttle.internal.instruction.PlusListInstruction
import shuttle.internal.instruction.PlusMapInstruction
import shuttle.internal.instruction.ProduceStreamInstruction
import shuttle.internal.instruction.ProgressionDownToOperationInstruction
import shuttle.internal.instruction.ProgressionOperationInstruction
import shuttle.internal.instruction.ProgressionUntilOperationInstruction
import shuttle.internal.instruction.PullExceptionInstruction
import shuttle.internal.instruction.PullLocalStreamInstruction
import shuttle.internal.instruction.PullStreamInstruction
import shuttle.internal.instruction.PutAllMapInstruction
import shuttle.internal.instruction.PutMapInstruction
import shuttle.internal.instruction.RandomListInstruction
import shuttle.internal.instruction.RankCompositeListInstruction
import shuttle.internal.instruction.RemArithmeticOperationInstruction
import shuttle.internal.instruction.RemoveAllListInstruction
import shuttle.internal.instruction.RemoveAtListInstruction
import shuttle.internal.instruction.RemoveListInstruction
import shuttle.internal.instruction.RemoveMapInstruction
import shuttle.internal.instruction.ReplaceAllListInstruction
import shuttle.internal.instruction.RequireElementListInstruction
import shuttle.internal.instruction.RequireNotNullRuntimeInstruction
import shuttle.internal.instruction.RequireRuntimeInstruction
import shuttle.internal.instruction.ResourceInstruction
import shuttle.internal.instruction.RetainAllListInstruction
import shuttle.internal.instruction.ReturnTaskInstruction
import shuttle.internal.instruction.ReversedListInstruction
import shuttle.internal.instruction.RuntimeInstruction
import shuttle.internal.instruction.SealedInstruction
import shuttle.internal.instruction.SetByteArrayInstruction
import shuttle.internal.instruction.SetListInstruction
import shuttle.internal.instruction.ShlShiftBitwiseOperationInstruction
import shuttle.internal.instruction.ShortConversionInstruction
import shuttle.internal.instruction.ShrShiftBitwiseOperationInstruction
import shuttle.internal.instruction.ShuffleListInstruction
import shuttle.internal.instruction.ShuffledListInstruction
import shuttle.internal.instruction.SizeOperationInstruction
import shuttle.internal.instruction.SortByDescendingListInstruction
import shuttle.internal.instruction.SortByListInstruction
import shuttle.internal.instruction.SplitStringListInstruction
import shuttle.internal.instruction.StackInstruction
import shuttle.internal.instruction.StartsWithStringOperationInstruction
import shuttle.internal.instruction.StreamInstruction
import shuttle.internal.instruction.StringConversionInstruction
import shuttle.internal.instruction.SubArithmeticOperationInstruction
import shuttle.internal.instruction.SubListInstruction
import shuttle.internal.instruction.SwitchJumpInstruction
import shuttle.internal.instruction.SwitchSealedInstruction
import shuttle.internal.instruction.TakeLastListInstruction
import shuttle.internal.instruction.TakeListInstruction
import shuttle.internal.instruction.TaskInstruction
import shuttle.internal.instruction.ThrowExceptionInstruction
import shuttle.internal.instruction.TimeInstruction
import shuttle.internal.instruction.ToJumpInstruction
import shuttle.internal.instruction.ToListInstruction
import shuttle.internal.instruction.ToMapInstruction
import shuttle.internal.instruction.ToSetInstruction
import shuttle.internal.instruction.UnlockMutexInstruction
import shuttle.internal.instruction.UshrShiftBitwiseOperationInstruction
import shuttle.internal.instruction.ValuesMapInstruction
import shuttle.internal.instruction.VariableInstruction
import shuttle.internal.instruction.WindowedListInstruction
import shuttle.internal.instruction.XorBitwiseOperationInstruction
import shuttle.internal.instruction.ZipListInstruction
import shuttle.server.ServerLimits
import shuttle.server.fault.ServerFault
import shuttle.server.interpreter.RuntimeValue.OfBoolean
import shuttle.server.interpreter.RuntimeValue.OfByte
import shuttle.server.interpreter.RuntimeValue.OfChar
import shuttle.server.interpreter.RuntimeValue.OfDouble
import shuttle.server.interpreter.RuntimeValue.OfFloat
import shuttle.server.interpreter.RuntimeValue.OfInt
import shuttle.server.interpreter.RuntimeValue.OfLong
import shuttle.server.interpreter.RuntimeValue.OfShort
import shuttle.server.interpreter.RuntimeValue.OfString

// One task of an invocation: a frame of locals, an operand stack and its catch handlers.
// The root task starts at the first instruction, launched tasks after their launch instruction.
// It is the coroutine context element of the coroutine running it, so the lambdas its suspending
// calls call know which call they come from.
internal class Task(
    val invocation: Invocation,
    private var next: Int,
    private val locals: Array<Any?>,
    private val stack: ArrayDeque<RuntimeValue> = ArrayDeque(),
    // The frames of the instruction that started the task, innermost first: the launch, the call
    // whose function called its lambda, or the collection opening its flow. Empty for the program.
    private val caller: List<Int> = emptyList(),
    // The body of a lambda that is not suspend, run in place by its caller. Its calls run alone,
    // and its blocking calls in place.
    val inPlace: Boolean = false
) : AbstractCoroutineContextElement(Task) {

    private val program = invocation.program
    private val host = invocation.host

    private val handlers = ArrayDeque<Handler>()

    private var ended = false
    private var result: RuntimeValue? = null

    // The instruction running, where the throwables it raises come from.
    private var current = 0

    // The frames of the instruction running, innermost first: it, then those that started the task.
    val frames: List<Int>
        get() = listOf(current) + caller

    // The job of the coroutine running the task, which a loop checks so it still stops when
    // cancelled.
    var job: Job? = null
        private set

    // The backward jumps left before the loop checks whether the task was cancelled.
    private var untilCheck = 1

    // What the task left on its stack once it ended, like the result fields of a lambda.
    val remaining: ArrayDeque<RuntimeValue>
        get() = stack

    // A handler jumps to its index with the stack truncated to its depth.
    private class Handler(val index: Int, val depth: Int)

    // A mutable variable shared with the tasks launched after its declaration.
    // Its id tells the flows sharing it apart from those having their own.
    class Cell(val id: Int, var value: RuntimeValue)

    // The element this producer emitted last, when its collection steps it. Its run stops there
    // until the collection asks for the next element.
    private var emitted: Element? = null

    fun takeEmitted(): Element? = emitted.also { emitted = null }

    // The task, a lambda body or a producer, this one runs in place meanwhile. A suspend lambda
    // called then finds it as its caller through the task of the coroutine.
    private var stepping: Task? = null

    // What the functions it calls write their results with, made at its first call.
    private var resultWriter: StackFunctionResultWriter? = null

    fun running(): Task = stepping?.running() ?: this

    // Runs the block, which runs this task, for its caller: a lambda body for the task whose call
    // calls it, a producer for the task collecting it. From the very coroutine of the caller,
    // where nothing else runs meanwhile, it runs in place, which costs no new coroutine. From any
    // other, like one a service function launched, it runs with this task in its context, on the
    // invocation dispatcher. The block gets the job the task stops with. A caller that knows the
    // job of the current coroutine gives it. Inline, so a step of a producer costs no lambda.
    suspend inline fun <T> runFor(
        caller: Task?,
        current: Job? = null,
        crossinline block: suspend (job: Job?) -> T
    ): T {
        val job = current ?: currentCoroutineContext()[Job]

        if (caller == null || job == null || job !== caller.job) {
            return withContext(invocation.dispatcher + this) { block(coroutineContext.job) }
        }

        caller.stepping = this

        try {
            return block(job)
        } finally {
            caller.stepping = null
        }
    }

    // The collection of this producer stopped, so its emit fails with the cancellation. A finally
    // block runs, then the task goes on, or the cancellation leaves it.
    fun stop(cause: CancellationException) = recover(cause)

    // A task inside more tasks than its session allows fails before it runs.
    init {
        if (caller.size > invocation.limits.depth) {
            throw LimitExceededException(ServerLimits::depth.name)
        }
    }

    // Runs until the task ends or returns, or until the end of the program.
    // A stepped producer runs under the job of its consumer, which stops it when cancelled.
    suspend fun run(job: Job? = null): RuntimeValue? {
        this.job = job ?: currentCoroutineContext()[Job]

        while (true) {
            val instruction = steps() ?: return result

            try {
                suspending(instruction)
            } catch (cause: Throwable) {
                failed(cause)
            }
        }
    }

    // Runs the instructions that never suspend, outside the state machine of a suspend function,
    // whose locals Kotlin/JS keeps as fields. Returns the next one that may suspend, or null once
    // the task ended or emitted.
    private fun steps(): Instruction? {
        val instructions = program.instructions
        val size = instructions.size

        while (!ended && emitted == null && next < size) {
            invocation.spend()

            current = next++
            val instruction = instructions[current]

            try {
                if (!step(instruction)) {
                    return instruction
                }
            } catch (cause: Throwable) {
                failed(cause)
            }
        }

        return null
    }

    // Hands the failure of an instruction to the program, except those that end the invocation.
    private fun failed(cause: Throwable) {
        when (cause) {
            is InvalidBytecode -> {
                cause.raisedAt(frames)
                throw cause
            }

            is AbortException, is LimitExceededException -> throw cause
            else -> recover(cause)
        }
    }

    // The innermost handler takes the throwable. Without one, it ends the task.
    // A cancellation goes through the handlers too, so finally blocks run.
    private fun recover(cause: Throwable) {
        val throwable = when (cause) {
            is ProgramException -> cause.throwable
            else -> RuntimeThrowable.Kotlin(cause, null)
        }

        throwable.raisedAt(frames)

        val handler = handlers.removeLastOrNull() ?: throw when (cause) {
            is ProgramException, is CancellationException -> cause
            else -> ProgramException(throwable)
        }

        unwind(handler, throwable)
    }

    // A throwable the program raises reaches its handler without being thrown, unless it has none.
    private fun raise(throwable: RuntimeThrowable) {
        throwable.raisedAt(frames)
        unwind(handlers.removeLastOrNull() ?: throw ProgramException(throwable), throwable)
    }

    private fun unwind(handler: Handler, throwable: RuntimeThrowable) {
        while (stack.size > handler.depth) {
            stack.removeLast()
        }

        stack.addLast(invocation.handle(throwable))
        next = handler.index
    }

    ///////////////////////////////////////////////////////////////////////////
    // Execution
    ///////////////////////////////////////////////////////////////////////////

    // Runs an instruction that never suspends. It goes by family, so each dispatch stays small
    // enough for the JIT to compile. False for an instruction that may suspend. The most frequent
    // families come first, since every failed type check costs a call on JS.
    private fun step(instruction: Instruction): Boolean = when (instruction) {
        is VariableInstruction -> executeVariable(instruction)
        is OperationInstruction -> executeOperation(instruction)

        is JumpInstruction -> {
            jump(instruction)
            true
        }

        is StreamInstruction -> executeStream(instruction)
        is ListInstruction -> executeList(instruction)
        is CallInstruction -> callRegular(instruction)
        is StackInstruction -> executeStack(instruction)
        is LiteralInstruction -> executeLiteral(instruction)
        is ConversionInstruction -> executeConversion(instruction)
        is SealedInstruction -> executeSealed(instruction)
        is MapInstruction -> executeMap(instruction)

        is SwitchJumpInstruction -> {
            switch(instruction)
            true
        }

        is ExceptionInstruction -> executeException(instruction)
        is RuntimeInstruction -> executeRuntime(instruction)
        is TaskInstruction -> executeTask(instruction)
        is MutexInstruction -> executeMutex(instruction)
        is TimeInstruction -> executeTime(instruction)
        is LambdaInstruction -> executeLambda(instruction)
        is ResourceInstruction -> executeResource(instruction)
    }

    // Runs an instruction that may suspend.
    private suspend fun suspending(instruction: Instruction) {
        when (instruction) {
            is CallInstruction -> call(instruction)
            is ToListInstruction -> toList()
            is EchoRuntimeInstruction -> host.echo(pop().asString())
            is JoinTaskInstruction -> invocation.task(pop()).join()
            is AwaitTaskInstruction -> push(invocation.task(pop()).await() ?: Null)
            is AwaitTimeoutTaskInstruction -> awaitTimeout()
            is LockMutexInstruction -> resolve<Mutex>(pop()).lock(owner = this)
            is DelayTimeInstruction -> delay(pop().asLong())
            is DelayDurationTimeInstruction -> delay(popDuration())
            is EmitStreamInstruction -> emit(instruction)
            is OpenStreamInstruction -> open()
            is NextStreamInstruction -> next(instruction)
            is CloseStreamInstruction -> close()
            else -> error("${instruction::class.simpleName} never suspends")
        }
    }

    private fun executeVariable(instruction: VariableInstruction): Boolean {
        when (instruction) {
            is ConstantLoadVariableInstruction -> push(program.constant(instruction.index))
            is LocalLoadVariableInstruction -> push(load(instruction.index))
            is LocalStoreVariableInstruction -> store(instruction.index, pop())

            is LocalDeclareVariableInstruction ->
                locals[instruction.index.toInt()] = invocation.variable(pop())

            is LocalPullVariableInstruction -> push(host.import(instruction.index))
            is LocalIncVariableInstruction -> update(instruction.index, RuntimeValue::increment)
            is LocalDecVariableInstruction -> update(instruction.index, RuntimeValue::decrement)

            is LocalPushVariableInstruction ->
                invocation.export(instruction.index, load(instruction.index))
        }

        return true
    }

    private fun executeStack(instruction: StackInstruction): Boolean {
        when (instruction) {
            is DropStackInstruction -> {
                val _ = pop()
            }

            is DupStackInstruction -> push(peek())
        }

        return true
    }

    private fun executeOperation(instruction: OperationInstruction): Boolean {
        when (instruction) {
            is AddArithmeticOperationInstruction -> {
                binary(RuntimeValue::plus)
                checkText(peek())
            }

            is SubArithmeticOperationInstruction -> binary(RuntimeValue::minus)
            is MulArithmeticOperationInstruction -> binary(RuntimeValue::times)
            is DivArithmeticOperationInstruction -> binary(RuntimeValue::div)
            is RemArithmeticOperationInstruction -> binary(RuntimeValue::rem)
            is NegArithmeticOperationInstruction -> push(pop().negate())
            is IncArithmeticOperationInstruction -> push(pop().increment())
            is DecArithmeticOperationInstruction -> push(pop().decrement())
            is AndBitwiseOperationInstruction -> binary(RuntimeValue::and)
            is OrBitwiseOperationInstruction -> binary(RuntimeValue::or)
            is XorBitwiseOperationInstruction -> binary(RuntimeValue::xor)
            is NotBitwiseOperationInstruction -> push(pop().inv())
            is ShlShiftBitwiseOperationInstruction -> shift(RuntimeValue::shl)
            is ShrShiftBitwiseOperationInstruction -> shift(RuntimeValue::shr)
            is UshrShiftBitwiseOperationInstruction -> shift(RuntimeValue::ushr)
            is AndLogicalOperationInstruction -> binary(RuntimeValue::and)
            is OrLogicalOperationInstruction -> binary(RuntimeValue::or)
            is NotLogicalOperationInstruction -> push(OfBoolean(!pop().asBoolean()))

            is EqComparisonOperationInstruction ->
                binary { left, right -> OfBoolean(equal(left, right)) }

            is NeqComparisonOperationInstruction ->
                binary { left, right -> OfBoolean(!equal(left, right)) }

            is LtComparisonOperationInstruction -> compare { it < 0 }
            is LteComparisonOperationInstruction -> compare { it <= 0 }
            is GtComparisonOperationInstruction -> compare { it > 0 }
            is GteComparisonOperationInstruction -> compare { it >= 0 }
            is ContainsComparisonOperationInstruction -> contains(untilEnd = false)
            is ContainsUntilComparisonOperationInstruction -> contains(untilEnd = true)

            is CompositeComparisonOperationInstruction -> {
                val order = host.compositeOrder(instruction.key)
                push(OfInt(order.compare(OperandArgumentReader(stack))))
            }

            is IsNullComparisonOperationInstruction -> push(OfBoolean(pop() is Null))
            is IsNotNullComparisonOperationInstruction -> push(OfBoolean(pop() !is Null))
            is ProgressionOperationInstruction -> progression(To)
            is ProgressionUntilOperationInstruction -> progression(Until)
            is ProgressionDownToOperationInstruction -> progression(DownTo)
            is SizeOperationInstruction -> push(OfInt(size(pop())))

            is GetOperationInstruction -> {
                val index = pop().asInt()
                push(get(pop(), index))
            }

            is ContainsStringOperationInstruction -> text { receiver, other ->
                receiver.contains(other, instruction.ignoreCase)
            }

            is StartsWithStringOperationInstruction -> text { receiver, other ->
                receiver.startsWith(other, instruction.ignoreCase)
            }

            is EndsWithStringOperationInstruction -> text { receiver, other ->
                receiver.endsWith(other, instruction.ignoreCase)
            }
        }

        return true
    }

    private fun executeConversion(instruction: ConversionInstruction): Boolean {
        when (instruction) {
            is ByteConversionInstruction -> push(OfByte(pop().toByte()))
            is ShortConversionInstruction -> push(OfShort(pop().toShort()))
            is IntConversionInstruction -> push(OfInt(pop().toInt()))
            is LongConversionInstruction -> push(OfLong(pop().toLong()))
            is FloatConversionInstruction -> push(OfFloat(pop().toFloat()))
            is DoubleConversionInstruction -> push(OfDouble(pop().toDouble()))
            is CharConversionInstruction -> push(OfChar(pop().toChar()))
            is StringConversionInstruction -> pushText(pop().text())

            is CompositeStringConversionInstruction -> {
                val text = host.compositeText(instruction.key)
                pushText(text(OperandArgumentReader(stack)))
            }
        }

        return true
    }

    private fun executeLiteral(instruction: LiteralInstruction): Boolean {
        when (instruction) {
            is NullLiteralInstruction -> push(Null)
        }

        return true
    }

    private fun executeList(instruction: ListInstruction): Boolean {
        when (instruction) {
            is CreateListInstruction -> createList(instruction)
            is ToListInstruction -> return false
            is FirstListInstruction -> push(invocation.handle(elements(pop()).first()))
            is LastListInstruction -> push(invocation.handle(elements(pop()).last()))
            is FirstOrNullListInstruction -> push(handleOrNull(elements(pop()).firstOrNull()))
            is LastOrNullListInstruction -> push(handleOrNull(elements(pop()).lastOrNull()))

            is GetOrNullListInstruction -> {
                val index = pop().asInt()
                push(handleOrNull(elements(pop()).elementAtOrNull(index)))
            }

            is IndexOfListInstruction -> indexOf(instruction.fields, last = false)
            is LastIndexOfListInstruction -> indexOf(instruction.fields, last = true)

            is ContainsListInstruction -> {
                val element = element(instruction.fields)
                push(OfBoolean(element in elements(pop())))
            }

            is SubListInstruction -> {
                val end = pop().asInt()
                val start = pop().asInt()
                push(invocation.handle(list(pop()).subList(start, end)))
            }

            is PlusListInstruction -> {
                val other = elements(pop())
                push(invocation.handle(collection(pop()) { it + other }))
            }

            is PlusElementListInstruction -> {
                val element = element(instruction.fields)
                push(invocation.handle(collection(pop()) { it + element }))
            }

            is MinusListInstruction -> {
                val other = elements(pop())
                push(invocation.handle(collection(pop()) { it - other.toSet() }))
            }

            is MinusElementListInstruction -> {
                val element = element(instruction.fields)
                push(invocation.handle(collection(pop()) { it - element }))
            }

            is ReversedListInstruction -> push(invocation.handle(elements(pop()).reversed()))

            is EqualsListInstruction -> {
                val other = pop().asHandle()
                push(OfBoolean(pop().asHandle() == other))
            }

            is ToSetInstruction -> push(invocation.handle(LinkedHashSet(elements(pop()))))
            is CopyListInstruction -> push(invocation.handle(ArrayList(elements(pop()))))

            is SetListInstruction -> {
                val element = element(instruction.fields)
                val index = pop().asInt()
                push(invocation.handle(invocation.mutableList(pop()).set(index, element)))
            }

            is AddListInstruction -> {
                val element = element(instruction.fields)
                growing(invocation.mutableList(pop())).add(element)
            }

            is AddSetInstruction -> {
                val element = element(instruction.fields)
                push(OfBoolean(growing(invocation.mutableCollection(pop())).add(element)))
            }

            is InsertListInstruction -> {
                val element = element(instruction.fields)
                val index = pop().asInt()
                growing(invocation.mutableList(pop())).add(index, element)
            }

            is RemoveListInstruction -> {
                val element = element(instruction.fields)
                push(OfBoolean(invocation.mutableCollection(pop()).remove(element)))
            }

            is RemoveAtListInstruction -> {
                val index = pop().asInt()
                push(invocation.handle(invocation.mutableList(pop()).removeAt(index)))
            }

            // The elements are copied first, so a collection may add itself.
            is AddAllListInstruction -> {
                val other = elements(pop()).toList()
                val collection = growing(invocation.mutableCollection(pop()), other.size)

                push(OfBoolean(collection.addAll(other)))
            }

            is RemoveAllListInstruction -> {
                val other = elements(pop()).toHashSet()
                push(OfBoolean(invocation.mutableCollection(pop()).removeAll(other)))
            }

            is RetainAllListInstruction -> {
                val other = elements(pop()).toHashSet()
                push(OfBoolean(invocation.mutableCollection(pop()).retainAll(other)))
            }

            is ClearListInstruction -> when (val handle = pop().asHandle()) {
                is MutableMap<*, *> -> handle.clear()
                is MutableCollection<*> -> handle.clear()
                else -> invalid("The handle is not a mutable collection")
            }

            is FillListInstruction -> {
                val element = element(instruction.fields)
                invocation.mutableList(pop()).fill(element)
            }

            // The elements are copied first, so a list may replace itself.
            is ReplaceAllListInstruction -> {
                val other = elements(pop()).toList()
                val list = invocation.mutableList(pop())

                if (other.size != list.size) {
                    invalid("A list is replaced by as many elements as it holds")
                }

                other.forEachIndexed { index, element -> list[index] = element }
            }

            is SortByListInstruction -> sortBy(descending = false)
            is SortByDescendingListInstruction -> sortBy(descending = true)
            is RankCompositeListInstruction -> rank(instruction)

            is RequireElementListInstruction -> {
                val message = pop().asString()
                val value = pop()

                if (value is Null) {
                    throw NoSuchElementException(message)
                }

                push(value)
            }

            is MaxIndexListInstruction -> push(OfInt(bestIndex(pop(), max = true)))
            is MinIndexListInstruction -> push(OfInt(bestIndex(pop(), max = false)))

            is ContainsAllListInstruction -> {
                val other = elements(pop())
                push(OfBoolean(elements(pop()).containsAll(other)))
            }

            is DistinctByListInstruction -> {
                val keys = list(pop())
                val seen = HashSet<Element>()
                val elements = elements(pop()).filterIndexedTo(ArrayList()) { index, _ ->
                    seen.add(keys[index])
                }

                push(invocation.handle(elements))
            }

            is IntersectListInstruction -> {
                val other = elements(pop()).toHashSet()
                push(invocation.handle(elements(pop()).filterTo(LinkedHashSet()) { it in other }))
            }

            is ZipListInstruction -> {
                val other = elements(pop())
                push(invocation.handle(elements(pop()).zip(other, ::entryOf)))
            }

            is ChunkedListInstruction -> {
                val size = pop().asInt()
                push(invocation.handle(elements(pop()).chunked(size) { nested(it.toList()) }))
            }

            // Each window copies its elements.
            is WindowedListInstruction -> {
                val partial = pop().asBoolean()
                val step = pop().asInt()
                val size = pop().asInt()
                val elements = elements(pop())
                val count = elements.size.toLong() / step.coerceAtLeast(1) + 1

                invocation.limits.checkSize(count * size)

                val windows = elements.windowed(size, step, partial) { nested(it.toList()) }
                push(invocation.handle(windows))
            }

            is TakeListInstruction -> {
                val count = pop().asInt()
                push(invocation.handle(elements(pop()).take(count)))
            }

            is TakeLastListInstruction -> {
                val count = pop().asInt()
                push(invocation.handle(elements(pop()).asList().takeLast(count)))
            }

            is DropListInstruction -> {
                val count = pop().asInt()
                push(invocation.handle(elements(pop()).drop(count)))
            }

            is DropLastListInstruction -> {
                val count = pop().asInt()
                push(invocation.handle(elements(pop()).asList().dropLast(count)))
            }

            is ShuffledListInstruction -> push(invocation.handle(elements(pop()).shuffled()))
            is RandomListInstruction -> push(invocation.handle(elements(pop()).random()))
            is ShuffleListInstruction -> invocation.mutableList(pop()).shuffle()

            // The elements are copied first, so a list may insert itself.
            is InsertAllListInstruction -> {
                val other = elements(pop()).toList()
                val index = pop().asInt()

                val list = growing(invocation.mutableList(pop()), other.size)
                push(OfBoolean(list.addAll(index, other)))
            }

            is SplitStringListInstruction -> {
                val limit = pop().asInt()
                val ignoreCase = pop().asBoolean()
                val delimiters = invocation.elements(pop()).map { it.leaves.single().text() }
                val text = pop().asString()

                val parts = text.split(
                    delimiters = delimiters.toTypedArray(),
                    ignoreCase = ignoreCase,
                    limit = limit
                )

                push(invocation.handle(parts.mapTo(ArrayList()) { leafElement(OfString(it)) }))
            }

            is LinesStringListInstruction -> {
                val lines = pop().asString().lines()
                push(invocation.handle(lines.mapTo(ArrayList()) { leafElement(OfString(it)) }))
            }

            is CharsStringListInstruction -> {
                val chars = pop().asString().toList()
                push(invocation.handle(chars.mapTo(ArrayList()) { leafElement(OfChar(it)) }))
            }

            is CreateByteArrayInstruction -> {
                val size = pop().asInt()
                invocation.limits.checkSize(size)

                push(RuntimeValue.OfByteArray(ByteArray(size)))
            }

            is SetByteArrayInstruction -> {
                val value = pop().asByte()
                val index = pop().asInt()
                pop().asByteArray()[index] = value
            }

            is BytesListInstruction -> {
                val bytes = pop().asByteArray().toList()
                push(invocation.handle(bytes.mapTo(ArrayList()) { leafElement(OfByte(it)) }))
            }
        }

        return true
    }

    private fun executeMap(instruction: MapInstruction): Boolean {
        when (instruction) {
            is CreateMapInstruction -> createMap(instruction)

            is ToMapInstruction -> {
                val fields = instruction.keyFields.toInt()
                push(invocation.handle(elements(pop()).toElementMap(fields)))
            }

            is GetMapInstruction -> {
                val key = element(instruction.keyFields)
                push(handleOrNull(map(pop())[key]))
            }

            is ContainsKeyMapInstruction -> {
                val key = element(instruction.keyFields)
                push(OfBoolean(map(pop()).containsKey(key)))
            }

            is ContainsValueMapInstruction -> {
                val value = element(instruction.valueFields)
                push(OfBoolean(map(pop()).containsValue(value)))
            }

            is KeysMapInstruction -> push(invocation.handle(map(pop()).keys))
            is ValuesMapInstruction -> push(invocation.handle(map(pop()).values))

            is EntriesMapInstruction -> {
                val fields = instruction.keyFields.toInt()

                val entries = when (val map = map(pop())) {
                    is MutableMap<Element, Element> -> MutableEntrySet(map, fields)
                    else -> EntrySet(map, fields)
                }

                push(invocation.handle(entries))
            }

            is CopyMapInstruction -> push(invocation.handle(LinkedHashMap(map(pop()))))

            is PlusMapInstruction -> {
                val other = map(pop())
                val entries = LinkedHashMap(map(pop()))

                entries.putAll(other)
                push(invocation.handle(entries))
            }

            // The key was pushed last, so it is on top.
            is PlusEntryMapInstruction -> {
                val key = element(instruction.keyFields)
                val value = element(instruction.valueFields)
                val entries = LinkedHashMap(map(pop()))

                entries[key] = value
                push(invocation.handle(entries))
            }

            is MinusKeyMapInstruction -> {
                val key = element(instruction.keyFields)
                val entries = LinkedHashMap(map(pop()))

                entries.remove(key)
                push(invocation.handle(entries))
            }

            is MinusKeysMapInstruction -> {
                val keys = elements(pop()).toHashSet()
                val entries = LinkedHashMap(map(pop()))

                entries.keys.removeAll(keys)
                push(invocation.handle(entries))
            }

            is PutMapInstruction -> {
                val key = element(instruction.keyFields)
                val value = element(instruction.valueFields)
                push(handleOrNull(growing(invocation.mutableMap(pop())).put(key, value)))
            }

            is RemoveMapInstruction -> {
                val key = element(instruction.keyFields)
                push(handleOrNull(invocation.mutableMap(pop()).remove(key)))
            }

            // The entries are copied first, so a map may put itself.
            is PutAllMapInstruction -> {
                val other = LinkedHashMap(map(pop()))
                growing(invocation.mutableMap(pop()), other.size).putAll(other)
            }
        }

        return true
    }

    private fun executeSealed(instruction: SealedInstruction): Boolean {
        when (instruction) {
            is CreateSealedInstruction ->
                push(invocation.handle(SealedValue(instruction.case, element(instruction.fields))))

            is CaseSealedInstruction -> case(instruction)
            is SwitchSealedInstruction -> switch(instruction)
        }

        return true
    }

    private fun executeException(instruction: ExceptionInstruction): Boolean {
        when (instruction) {
            is CatchEnterExceptionInstruction ->
                handlers.addLast(Handler(instruction.handlerInstructionIndex.toInt(), stack.size))

            is CatchLeaveExceptionInstruction -> handlers.removeLast()

            is CheckExceptionInstruction -> {
                val throwable = resolve<RuntimeThrowable>(pop())
                val fault = host.fault(instruction.namespace, instruction.identifier)

                push(OfBoolean(throwable.isFault(fault, host)))
            }

            is CastExceptionInstruction -> cast(instruction)

            is CauseExceptionInstruction -> {
                val throwable = resolve<RuntimeThrowable>(pop())
                push(throwable.cause?.let(invocation::handle) ?: Null)
            }

            is MessageExceptionInstruction -> {
                val throwable = resolve<RuntimeThrowable>(pop())
                val message: RuntimeValue = throwable.throwable.message?.let(::OfString) ?: Null
                push(message)
            }

            is CreateExceptionInstruction -> create(instruction)

            is PullExceptionInstruction -> {
                val throwable = resolve<RuntimeThrowable>(pop())
                val fault = host.fault(instruction.namespace, instruction.identifier)

                push(throwable.leaves(fault, invocation)[instruction.field.toInt()])
            }

            is ThrowExceptionInstruction -> throwHandle(pop())
        }

        return true
    }

    private fun executeRuntime(instruction: RuntimeInstruction): Boolean {
        when (instruction) {
            is AbortRuntimeInstruction -> throw AbortException(pop().asInt())

            is RequireNotNullRuntimeInstruction -> if (peek() is Null) {
                throw NullPointerException()
            }

            is RequireRuntimeInstruction -> {
                val message = pop().asString()
                require(pop().asBoolean()) { message }
            }

            is EchoRuntimeInstruction -> return false
        }

        return true
    }

    private fun executeTask(instruction: TaskInstruction): Boolean {
        when (instruction) {
            is LaunchTaskInstruction -> {
                val task = Task(invocation, next, locals.copyOf(), caller = frames)
                push(invocation.launch(task, instruction.supervised))
                next = instruction.endIndex.toInt()
            }

            is EndTaskInstruction -> ended = true

            is ReturnTaskInstruction -> {
                result = pop()
                ended = true
            }

            is JoinTaskInstruction,
            is AwaitTaskInstruction,
            is AwaitTimeoutTaskInstruction -> return false

            is CancelTaskInstruction -> invocation.task(pop()).cancel()
            is IsActiveTaskInstruction -> push(OfBoolean(invocation.task(pop()).isActive))
            is IsCompletedTaskInstruction -> push(OfBoolean(invocation.task(pop()).isCompleted))
            is IsCancelledTaskInstruction -> push(OfBoolean(invocation.task(pop()).isCancelled))
        }

        return true
    }

    private fun executeMutex(instruction: MutexInstruction): Boolean {
        when (instruction) {
            is CreateMutexInstruction -> push(invocation.handle(Mutex()))
            is LockMutexInstruction -> return false
            is UnlockMutexInstruction -> resolve<Mutex>(pop()).unlock(owner = this)
        }

        return true
    }

    private fun executeTime(instruction: TimeInstruction): Boolean {
        when (instruction) {
            is MarkTimeInstruction -> push(invocation.handle(TimeSource.Monotonic.markNow()))

            is ElapsedTimeInstruction -> resolve<TimeMark>(pop()).elapsedNow()
                .toComponents { seconds, nanoseconds ->
                    push(OfLong(seconds))
                    push(OfInt(nanoseconds))
                }

            is DelayTimeInstruction, is DelayDurationTimeInstruction -> return false
        }

        return true
    }

    private fun executeStream(instruction: StreamInstruction): Boolean {
        when (instruction) {
            is ImportStreamInstruction ->
                push(invocation.handle(FlowSource.Client(instruction.stream, parent = null)))

            is ImportNestedStreamInstruction -> importNested(instruction)

            is ImportCollectorStreamInstruction ->
                push(invocation.handle(CollectorTarget.Client(instruction.collector)))

            is ProduceStreamInstruction -> produce(instruction)
            is BufferStreamInstruction -> buffer(instruction)

            is NextStreamInstruction -> return nextListed(instruction)

            is EmitStreamInstruction -> return emitStepped(instruction)

            is OpenStreamInstruction,
            is CloseStreamInstruction -> return false

            is PullStreamInstruction -> push(pull(pop(), instruction.field))
            is PullLocalStreamInstruction -> push(pull(load(instruction.local), instruction.field))
        }

        return true
    }

    private fun executeLambda(instruction: LambdaInstruction): Boolean {
        when (instruction) {
            is CreateLambdaInstruction -> lambda(instruction)

            is ImportCallbackLambdaInstruction -> {
                push(invocation.handle(invocation.clientCallback(instruction.callback)))
            }
        }

        return true
    }

    private fun executeResource(instruction: ResourceInstruction): Boolean {
        when (instruction) {
            is CloseResourceInstruction -> invocation.close(resolve<AutoCloseable>(pop()))
        }

        return true
    }

    // The duration runs out at worst once, then the task is cancelled and joined.
    private suspend fun awaitTimeout() {
        val duration = popDuration()
        val task = invocation.task(pop())
        val result = withTimeoutOrNull(duration) { task.await() ?: Null }

        if (result == null) {
            task.cancelAndJoin()
        }

        push(result ?: Null)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Stack and locals
    ///////////////////////////////////////////////////////////////////////////

    private fun push(value: RuntimeValue) = stack.addLast(value)

    // A string the program built, which its session limits.
    private fun checkText(value: RuntimeValue) {
        if (value is OfString) {
            invocation.limits.checkLength(value.value.length.toLong())
        }
    }

    private fun pushText(text: String) {
        invocation.limits.checkLength(text.length.toLong())
        push(OfString(text))
    }

    // A collection the program grows, checked before it does.
    private fun <C : Collection<*>> growing(collection: C, by: Int = 1): C {
        invocation.limits.checkSize(collection.size + by)
        return collection
    }

    private fun <M : Map<*, *>> growing(map: M, by: Int = 1): M {
        invocation.limits.checkSize(map.size + by)
        return map
    }

    private fun pop(): RuntimeValue = stack.removeLastOrNull() ?: invalid("The stack is empty")

    private fun peek(): RuntimeValue = stack.lastOrNull() ?: invalid("The stack is empty")

    // A duration is pushed as its whole seconds, then the nanoseconds of the second.
    private fun popDuration(): Duration {
        val nanoseconds = pop().asInt()
        return pop().asLong().seconds + nanoseconds.nanoseconds
    }

    // A local holding a cell reads and writes through it.
    private fun load(index: Short): RuntimeValue = when (val local = locals[index.toInt()]) {
        is Cell -> local.value
        is RuntimeValue -> local
        else -> invalid("Local $index is not initialized")
    }

    private fun store(index: Short, value: RuntimeValue) {
        when (val local = locals[index.toInt()]) {
            is Cell -> local.value = value
            else -> locals[index.toInt()] = value
        }
    }

    private inline fun update(index: Short, change: (value: RuntimeValue) -> RuntimeValue) =
        store(index, change(load(index)))

    ///////////////////////////////////////////////////////////////////////////
    // Operations
    ///////////////////////////////////////////////////////////////////////////

    // Pops the right operand, then the left one.
    private inline fun binary(operation: (lhs: RuntimeValue, rhs: RuntimeValue) -> RuntimeValue) {
        val right = pop()
        push(operation(pop(), right))
    }

    private inline fun shift(operation: (value: RuntimeValue, count: Int) -> RuntimeValue) {
        val count = pop().asInt()
        push(operation(pop(), count))
    }

    private inline fun compare(test: (comparison: Int) -> Boolean) {
        binary { left, right -> OfBoolean(test(left.compareTo(right))) }
    }

    // Pops the second value, then the first, and compares them like the comparison instructions.
    private fun compared(comparison: Comparison): Boolean {
        val right = pop()
        val left = pop()

        return when (comparison) {
            Equal -> equal(left, right)
            NotEqual -> !equal(left, right)
            Less -> left.compareTo(right) < 0
            LessOrEqual -> left.compareTo(right) <= 0
            Greater -> left.compareTo(right) > 0
            GreaterOrEqual -> left.compareTo(right) >= 0
        }
    }

    private inline fun text(test: (receiver: String, other: String) -> Boolean) {
        val other = pop().asString()
        push(OfBoolean(test(pop().asString(), other)))
    }

    // Null equals only null.
    private fun equal(left: RuntimeValue, right: RuntimeValue): Boolean = left.equalLeaf(right)

    // Pops the value, the end and the start.
    private fun contains(untilEnd: Boolean) {
        val value = pop()
        val end = pop()
        val start = pop()
        val beforeEnd = value.compareTo(end).let { if (untilEnd) it < 0 else it <= 0 }

        push(OfBoolean(start.compareTo(value) <= 0 && beforeEnd))
    }

    // Pops the step, the end and the start.
    private fun progression(kind: ProgressionKind) {
        val step = pop()
        val end = pop()
        kind.evaluate(pop(), end, step).forEach(::push)
    }

    private fun jump(instruction: JumpInstruction) {
        val jumps = when (instruction) {
            is ToJumpInstruction -> true
            is IfFalseJumpInstruction -> !pop().asBoolean()
            is IfTrueJumpInstruction -> pop().asBoolean()
            is IfNullJumpInstruction -> pop() is Null
            is IfNotNullJumpInstruction -> pop() !is Null
            is CompareJumpInstruction -> compared(instruction.comparison)
        }

        if (jumps) {
            jumpTo(instruction.index.toInt())
        }
    }

    // A function that never suspends is called like any instruction that does not suspend.
    private fun callRegular(instruction: CallInstruction): Boolean {
        val function = host.function(instruction.namespace, instruction.identifier)

        if (function !is Regular) {
            return false
        }

        call(instruction, alone = true) { arguments, results -> function.call(arguments, results) }
        return true
    }

    private suspend fun call(instruction: CallInstruction) {
        val function = host.function(instruction.namespace, instruction.identifier)

        call(instruction, alone = inPlace) { arguments, results ->
            when (function) {
                is Regular -> function.call(arguments, results)
                is Suspend -> function.call(arguments, results)
                is Blocking -> function.call(arguments, results, BlockingCallImpl(this))
            }
        }
    }

    // A service failure keeps its namespace, so its own faults are tried first.
    // The failure of a stream the function reads, rethrown, stays the program throwable it was.
    // A call that never suspends runs alone, so the lambdas its function calls know it from the
    // invocation, like those of the only call in progress. A suspend lambda finds it in its
    // coroutine context.
    private inline fun call(
        instruction: CallInstruction,
        alone: Boolean,
        call: (arguments: StackFunctionArgumentReader, results: StackFunctionResultWriter) -> Unit
    ) {
        val streams = CallStreams(invocation, this)
        val arguments = StackFunctionArgumentReader(stack, streams)
        val results = resultWriter
            ?: StackFunctionResultWriter(stack, invocation).also { resultWriter = it }

        try {
            invocation.calling(this, alone) { call(arguments, results) }
        } catch (cause: CancellationException) {
            throw cause
        } catch (cause: InvalidBytecode) {
            throw cause
        } catch (cause: AbortException) {
            throw cause
        } catch (cause: LimitExceededException) {
            throw cause
        } catch (cause: Throwable) {
            val throwable = streams.failure(cause)
                ?: invocation.lambdaFailure(cause)
                ?: RuntimeThrowable.Kotlin(cause, instruction.namespace)

            raise(throwable)
        } finally {
            streams.end()
            invocation.leftCall()
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Exceptions
    ///////////////////////////////////////////////////////////////////////////

    // Pops the data leaves, the first one on top, then the cause.
    // The model is built here, so a created fault is read and sent like a matched one.
    private fun create(instruction: CreateExceptionInstruction) {
        val namespace = instruction.namespace
        val identifier = instruction.identifier

        val fault = host.fault(namespace, identifier) as? ServerFault.Concrete
            ?: invalid("Fault $identifier of service $namespace is abstract")

        val model = fault.read(OperandArgumentReader(stack))
        val cause = pop().takeUnless { it is Null }?.let { resolve<RuntimeThrowable>(it) }
        val throwable = RuntimeThrowable.Fault(FaultMatch(fault, model, host.faults), cause)

        throwable.raisedAt(frames)
        push(invocation.handle(throwable))
    }

    // A rethrown cancellation stays a cancellation.
    private fun throwHandle(handle: RuntimeValue) {
        val throwable = resolve<RuntimeThrowable>(handle)

        if (throwable is RuntimeThrowable.Kotlin && throwable.throwable is CancellationException) {
            throw throwable.throwable
        }

        raise(throwable)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Lambdas
    ///////////////////////////////////////////////////////////////////////////

    // The body runs only when a service function calls the lambda.
    private fun lambda(instruction: CreateLambdaInstruction) {
        push(invocation.handle(Lambda(invocation, next, locals.copyOf())))
        next = instruction.endIndex.toInt()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Streams
    ///////////////////////////////////////////////////////////////////////////

    // Only an element of a client flow has nested flows.
    private fun importNested(instruction: ImportNestedStreamInstruction) {
        val parent = resolve<Element>(pop()).parent
            ?: invalid("The element is not one of a client flow")

        push(invocation.handle(FlowSource.Client(instruction.stream, parent)))
    }

    // The flow is cold. Its producer runs only when it is collected.
    private fun produce(instruction: ProduceStreamInstruction) {
        val end = instruction.endIndex.toInt()

        val stepped = instruction.stepped
        val source = FlowSource.Produced(invocation, next, end, locals.copyOf(), stepped)

        push(invocation.handle(source))
        next = end
    }

    // Kotlin's conflated capacity drops elements, which no flow does here.
    private fun buffer(instruction: BufferStreamInstruction) {
        val capacity = instruction.capacity

        if (capacity < 0 && capacity != Channel.BUFFERED) {
            invalid("A flow cannot be buffered with capacity $capacity")
        }

        push(invocation.handle(invocation.source(pop()).buffered(capacity)))
    }

    // A stepped producer stops at its emit, without suspending. Its collection takes the element.
    private fun emitStepped(instruction: EmitStreamInstruction): Boolean {
        val fields = instruction.fields.toInt()
        val collector = stack.getOrNull(stack.lastIndex - fields) ?: invalid("The stack is empty")
        val target = resolve<CollectorTarget>(collector)

        if (target !is CollectorTarget.Stepped || target.producer !== this) {
            return false
        }

        val leaves = List(fields) { pop() }
        val _ = pop()

        emitted = Element(leaves)
        return true
    }

    // Pops the fields, the first one on top, then the collector.
    private suspend fun emit(instruction: EmitStreamInstruction) {
        val leaves = List(instruction.fields.toInt()) { pop() }
        invocation.emit(resolve<CollectorTarget>(pop()), leaves)
    }

    private suspend fun open() {
        val source = invocation.source(pop())
        push(invocation.handle(invocation.open(source, this)))
    }

    private suspend fun next(instruction: NextStreamInstruction) {
        val collection = resolve<FlowCollection>(load(instruction.collection))

        val element = when (collection) {
            is FlowCollection.Stepped -> collection.next(this, job)
            else -> invocation.next(collection, this)
        }

        stepTo(instruction, element)
    }

    // A collection in memory gives its next element without suspending.
    private fun nextListed(instruction: NextStreamInstruction): Boolean {
        val collection = resolve<FlowCollection>(load(instruction.collection))

        if (collection !is FlowCollection.Listed) {
            return false
        }

        stepTo(instruction, collection.next())
        return true
    }

    // Keeps the element handle, or null at the end, and goes on with the loop while there is one.
    private fun stepTo(instruction: NextStreamInstruction, element: Element?) {
        val handle: RuntimeValue = if (element == null) Null else RuntimeValue.OfHandle(element)
        store(instruction.element, handle)

        if (element != null) {
            jumpTo(instruction.index.toInt())
        }
    }

    private suspend fun close() {
        invocation.close(resolve<FlowCollection>(pop()), this)
    }

    // A null element is the element of an absent value, whose fields are null too.
    // A sealed value reads the fields of its case like an element.
    private fun pull(value: RuntimeValue, field: Short): RuntimeValue {
        if (value is Null) {
            return Null
        }

        val element = sealed(value)?.fields ?: resolve<Element>(value)
        return element.leaves[field.toInt()]
    }

    ///////////////////////////////////////////////////////////////////////////
    // Sealed values
    ///////////////////////////////////////////////////////////////////////////

    // Like as? or, when strict, like as.
    private fun cast(instruction: CastExceptionInstruction) {
        val value = pop()
        val throwable = resolve<RuntimeThrowable>(value)
        val fault = host.fault(instruction.namespace, instruction.identifier)

        when {
            throwable.isFault(fault, host) -> push(value)
            !instruction.strict -> push(Null)
            else -> throw ClassCastException("The throwable is not a ${fault.name}")
        }
    }

    private fun case(instruction: CaseSealedInstruction) {
        val value = pop()
        val case = if (value is Null) null else resolve<SealedValue>(value).case

        if (case != null && case in instruction.first..instruction.last) {
            push(value)
            return
        }

        if (!instruction.strict) {
            push(Null)
            return
        }

        if (case == null) {
            throw NullPointerException("A null value cannot be cast to a case")
        }

        throw ClassCastException("Case $case is not one of the cases of the type")
    }

    // Null for null, or for a handle of another kind.
    private fun sealed(value: RuntimeValue): SealedValue? =
        (value as? RuntimeValue.OfHandle)?.value as? SealedValue

    // Null, like a nullable enum, continues at the default.
    private fun switch(instruction: SwitchJumpInstruction) {
        val value = pop()
        val position = if (value is Null) null else value.asInt()
        val target = position?.let { instruction.targets.getOrNull(it - instruction.first) }

        jumpTo((target ?: instruction.default).toInt())
    }

    private fun switch(instruction: SwitchSealedInstruction) {
        val value = pop()
        val case = if (value is Null) null else resolve<SealedValue>(value).case
        val target = case?.let { instruction.targets.getOrNull(it - instruction.first) }

        jumpTo((target ?: instruction.default).toInt())
    }

    // Only a jump backward can loop, so only it checks for a cancellation, which stops a loop
    // without suspension point.
    private fun jumpTo(target: Int) {
        if (target <= current && --untilCheck == 0) {
            untilCheck = JUMPS_PER_CHECK
            job?.ensureActive()
        }

        next = target
    }

    ///////////////////////////////////////////////////////////////////////////
    // Lists
    ///////////////////////////////////////////////////////////////////////////

    private fun list(handle: RuntimeValue): List<Element> = invocation.list(handle)

    private fun elements(handle: RuntimeValue): Elements = invocation.elements(handle)

    // The elements as a list, a set copied in its order.
    private fun Elements.asList(): List<Element> = this as? List<Element> ?: toList()

    private fun map(handle: RuntimeValue): Map<Element, Element> = invocation.map(handle)

    // The result of an operation on a collection, a set for a set like Kotlin's, a list otherwise.
    private inline fun collection(
        handle: RuntimeValue,
        operation: (Iterable<Element>) -> Iterable<Element>
    ): Elements = when (val elements = elements(handle)) {
        is Set<Element> -> LinkedHashSet<Element>().apply { addAll(operation(elements)) }
        else -> operation(elements).toCollection(ArrayList())
    }

    private fun size(value: RuntimeValue): Int = when (value) {
        is OfHandle -> when (val handle = value.value) {
            is Map<*, *> -> handle.size
            else -> elements(value).size
        }

        else -> value.size()
    }

    // A list reads its element directly, a set walks to it, like Kotlin's elementAt.
    private fun get(value: RuntimeValue, index: Int): RuntimeValue = when (value) {
        is OfHandle -> invocation.handle(elements(value).elementAt(index))
        else -> value.get(index)
    }

    private fun handleOrNull(element: Element?): RuntimeValue =
        element?.let(invocation::handle) ?: Null

    // Pops an element given as an operand, its first field on top.
    // A stable sort of the elements by the first field of their keys.
    private fun sortBy(descending: Boolean) {
        val keys = list(pop())
        val elements = elements(pop()).toList()
        val ascending = Comparator<Int> { left, right -> compareKeys(keys[left], keys[right]) }

        // Not Comparator.reversed, a Java member that Android lacks before API 24.
        val reversed = Comparator<Int> { left, right -> ascending.compare(right, left) }
        val order = elements.indices.sortedWith(if (descending) reversed else ascending)

        push(invocation.handle(order.mapTo(ArrayList(elements.size), elements::get)))
    }

    private val Element.key: RuntimeValue
        get() = leaves.first()

    // Each composite read from its leaves, the first one on top, after its presence for an
    // optional one. A null one has no rank.
    private fun rank(instruction: RankCompositeListInstruction) {
        val order = host.compositeOrder(instruction.key)

        val transfers = list(pop()).map { element ->
            val leaves = if (instruction.optional) element.leaves.drop(1) else element.leaves
            val absent = instruction.optional && element.key is Null

            if (absent) null else LeavesArgumentReader(leaves)
        }

        val ranks = order.ranks(transfers).map { rank ->
            val leaf: RuntimeValue = if (rank == null) Null else OfInt(rank)
            leafElement(leaf)
        }

        push(invocation.handle(ranks))
    }

    // Like Kotlin's compareValues, a null key comes first.
    private fun compareKeys(left: Element, right: Element): Int = when {
        left.key is Null -> if (right.key is Null) 0 else -1
        right.key is Null -> 1
        else -> left.key.compareTo(right.key)
    }

    // The index of the first greatest or least key, by its first field, or -1 without keys.
    private fun bestIndex(handle: RuntimeValue, max: Boolean): Int {
        val keys = elements(handle).asList()
        var best = if (keys.isEmpty()) -1 else 0

        for (index in 1 until keys.size) {
            val order = compareKeys(keys[index], keys[best])

            if (if (max) order > 0 else order < 0) {
                best = index
            }
        }

        return best
    }

    // An element of a single leaf, like a String of a split.
    private fun leafElement(value: RuntimeValue): Element = Element(listOf(value))

    // An element holding a list, like a chunk.
    private fun nested(elements: List<Element>): Element = leafElement(invocation.handle(elements))

    // The entries were pushed in order, each a key then a value. A repeated key keeps its first
    // place and takes the last value.
    private fun createMap(instruction: CreateMapInstruction) {
        val entryFields = (instruction.keyFields + instruction.valueFields).toShort()
        val pushed = List(instruction.size.toInt()) { element(entryFields) }.asReversed()

        push(invocation.handle(pushed.toElementMap(instruction.keyFields.toInt())))
    }

    private fun element(fields: Short): Element =
        Element(if (fields.toInt() == 1) listOf(pop()) else List(fields.toInt()) { pop() })

    // The elements were pushed in order, so the last one is on top.
    // The list is mutable, as an array built by a program is.
    private fun createList(instruction: CreateListInstruction) {
        val elements = MutableList(instruction.size.toInt()) { element(instruction.fields) }
        elements.reverse()
        push(invocation.handle(elements))
    }

    private fun indexOf(fields: Short, last: Boolean) {
        val element = element(fields)
        val elements = list(pop())

        val index = if (last) elements.lastIndexOf(element) else elements.indexOf(element)

        push(OfInt(index))
    }

    // Collects the whole flow, closing the collection on every way out.
    private suspend fun toList() {
        val collection = invocation.open(invocation.source(pop()), this)

        val elements = try {
            buildList {
                while (true) {
                    add(invocation.next(collection, this@Task) ?: break)
                }
            }
        } finally {
            invocation.close(collection, this)
        }

        push(invocation.handle(elements))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object Key : CoroutineContext.Key<Task>
}

// A loop checks whether its task was cancelled every so many iterations, since each check reads
// the job.
private const val JUMPS_PER_CHECK = 256
