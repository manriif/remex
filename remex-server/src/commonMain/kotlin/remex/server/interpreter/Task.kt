/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.server.interpreter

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
import remex.LimitExceededException
import remex.adapter.LeafReader
import remex.internal.instruction.AbortRuntimeInstruction
import remex.internal.instruction.AddAllListInstruction
import remex.internal.instruction.AddArithmeticOperationInstruction
import remex.internal.instruction.AddListInstruction
import remex.internal.instruction.AddSetInstruction
import remex.internal.instruction.AndBitwiseOperationInstruction
import remex.internal.instruction.AwaitTaskInstruction
import remex.internal.instruction.AwaitTimeoutTaskInstruction
import remex.internal.instruction.AwaitValuesTaskInstruction
import remex.internal.instruction.BufferStreamInstruction
import remex.internal.instruction.ByteConversionInstruction
import remex.internal.instruction.BytesListInstruction
import remex.internal.instruction.CallInstruction
import remex.internal.instruction.CancelTaskInstruction
import remex.internal.instruction.CaseSealedInstruction
import remex.internal.instruction.CastExceptionInstruction
import remex.internal.instruction.CatchEnterExceptionInstruction
import remex.internal.instruction.CatchLeaveExceptionInstruction
import remex.internal.instruction.CauseExceptionInstruction
import remex.internal.instruction.CharConversionInstruction
import remex.internal.instruction.CharsStringListInstruction
import remex.internal.instruction.CheckExceptionInstruction
import remex.internal.instruction.ChunkedListInstruction
import remex.internal.instruction.ClearListInstruction
import remex.internal.instruction.CloseResourceInstruction
import remex.internal.instruction.CloseStreamInstruction
import remex.internal.instruction.CompareJumpInstruction
import remex.internal.instruction.Comparison
import remex.internal.instruction.CompositeStringConversionInstruction
import remex.internal.instruction.ConcatStringOperationInstruction
import remex.internal.instruction.ConstantLoadVariableInstruction
import remex.internal.instruction.ContainsAllListInstruction
import remex.internal.instruction.ContainsComparisonOperationInstruction
import remex.internal.instruction.ContainsKeyMapInstruction
import remex.internal.instruction.ContainsListInstruction
import remex.internal.instruction.ContainsStringOperationInstruction
import remex.internal.instruction.ContainsUntilComparisonOperationInstruction
import remex.internal.instruction.ContainsValueMapInstruction
import remex.internal.instruction.ConversionInstruction
import remex.internal.instruction.CopyListInstruction
import remex.internal.instruction.CopyMapInstruction
import remex.internal.instruction.CreateByteArrayInstruction
import remex.internal.instruction.CreateExceptionInstruction
import remex.internal.instruction.CreateLambdaInstruction
import remex.internal.instruction.CreateListInstruction
import remex.internal.instruction.CreateMapInstruction
import remex.internal.instruction.CreateMutexInstruction
import remex.internal.instruction.CreateSealedInstruction
import remex.internal.instruction.DecArithmeticOperationInstruction
import remex.internal.instruction.DelayDurationTimeInstruction
import remex.internal.instruction.DelayTimeInstruction
import remex.internal.instruction.DistinctByListInstruction
import remex.internal.instruction.DivArithmeticOperationInstruction
import remex.internal.instruction.DoubleConversionInstruction
import remex.internal.instruction.DropLastListInstruction
import remex.internal.instruction.DropListInstruction
import remex.internal.instruction.DropStackInstruction
import remex.internal.instruction.DupStackInstruction
import remex.internal.instruction.EchoRuntimeInstruction
import remex.internal.instruction.ElapsedTimeInstruction
import remex.internal.instruction.EmitStreamInstruction
import remex.internal.instruction.EndTaskInstruction
import remex.internal.instruction.EndsWithStringOperationInstruction
import remex.internal.instruction.EntriesMapInstruction
import remex.internal.instruction.EqComparisonOperationInstruction
import remex.internal.instruction.EqualsListInstruction
import remex.internal.instruction.ExceptionInstruction
import remex.internal.instruction.FillListInstruction
import remex.internal.instruction.FirstListInstruction
import remex.internal.instruction.FirstOrNullListInstruction
import remex.internal.instruction.FloatConversionInstruction
import remex.internal.instruction.GetMapInstruction
import remex.internal.instruction.GetOperationInstruction
import remex.internal.instruction.GetOrNullListInstruction
import remex.internal.instruction.GtComparisonOperationInstruction
import remex.internal.instruction.GteComparisonOperationInstruction
import remex.internal.instruction.IfFalseJumpInstruction
import remex.internal.instruction.IfNotNullJumpInstruction
import remex.internal.instruction.IfNullJumpInstruction
import remex.internal.instruction.IfTrueJumpInstruction
import remex.internal.instruction.ImportCallbackLambdaInstruction
import remex.internal.instruction.ImportCollectorStreamInstruction
import remex.internal.instruction.ImportNestedStreamInstruction
import remex.internal.instruction.ImportStreamInstruction
import remex.internal.instruction.IncArithmeticOperationInstruction
import remex.internal.instruction.IndexOfListInstruction
import remex.internal.instruction.InsertAllListInstruction
import remex.internal.instruction.InsertListInstruction
import remex.internal.instruction.Instruction
import remex.internal.instruction.IntConversionInstruction
import remex.internal.instruction.IntersectListInstruction
import remex.internal.instruction.IsActiveTaskInstruction
import remex.internal.instruction.IsCancelledTaskInstruction
import remex.internal.instruction.IsCompletedTaskInstruction
import remex.internal.instruction.IsNotNullComparisonOperationInstruction
import remex.internal.instruction.IsNullComparisonOperationInstruction
import remex.internal.instruction.JoinTaskInstruction
import remex.internal.instruction.JoinToStringListInstruction
import remex.internal.instruction.JumpInstruction
import remex.internal.instruction.KeysMapInstruction
import remex.internal.instruction.LambdaInstruction
import remex.internal.instruction.LastIndexOfListInstruction
import remex.internal.instruction.LastListInstruction
import remex.internal.instruction.LastOrNullListInstruction
import remex.internal.instruction.LaunchTaskInstruction
import remex.internal.instruction.LinesStringListInstruction
import remex.internal.instruction.ListInstruction
import remex.internal.instruction.LiteralInstruction
import remex.internal.instruction.LocalDecVariableInstruction
import remex.internal.instruction.LocalDeclareVariableInstruction
import remex.internal.instruction.LocalIncVariableInstruction
import remex.internal.instruction.LocalLoadVariableInstruction
import remex.internal.instruction.LocalPullVariableInstruction
import remex.internal.instruction.LocalPushVariableInstruction
import remex.internal.instruction.LocalStoreVariableInstruction
import remex.internal.instruction.LockMutexInstruction
import remex.internal.instruction.LongConversionInstruction
import remex.internal.instruction.LtComparisonOperationInstruction
import remex.internal.instruction.LteComparisonOperationInstruction
import remex.internal.instruction.MapInstruction
import remex.internal.instruction.MarkTimeInstruction
import remex.internal.instruction.MaxIndexListInstruction
import remex.internal.instruction.MessageExceptionInstruction
import remex.internal.instruction.MinIndexListInstruction
import remex.internal.instruction.MinusElementListInstruction
import remex.internal.instruction.MinusKeyMapInstruction
import remex.internal.instruction.MinusKeysMapInstruction
import remex.internal.instruction.MinusListInstruction
import remex.internal.instruction.MulArithmeticOperationInstruction
import remex.internal.instruction.MutexInstruction
import remex.internal.instruction.NegArithmeticOperationInstruction
import remex.internal.instruction.NeqComparisonOperationInstruction
import remex.internal.instruction.NextStreamInstruction
import remex.internal.instruction.NoWhenBranchRuntimeInstruction
import remex.internal.instruction.NotBitwiseOperationInstruction
import remex.internal.instruction.NotLogicalOperationInstruction
import remex.internal.instruction.NullLiteralInstruction
import remex.internal.instruction.OpenStreamInstruction
import remex.internal.instruction.OperationInstruction
import remex.internal.instruction.OrBitwiseOperationInstruction
import remex.internal.instruction.OrderedComparisonOperationInstruction
import remex.internal.instruction.PlusElementListInstruction
import remex.internal.instruction.PlusEntryMapInstruction
import remex.internal.instruction.PlusListInstruction
import remex.internal.instruction.PlusMapInstruction
import remex.internal.instruction.ProduceStreamInstruction
import remex.internal.instruction.ProgressionDownToOperationInstruction
import remex.internal.instruction.ProgressionOperationInstruction
import remex.internal.instruction.ProgressionUntilOperationInstruction
import remex.internal.instruction.PullExceptionInstruction
import remex.internal.instruction.PullLocalStreamInstruction
import remex.internal.instruction.PullStreamInstruction
import remex.internal.instruction.PutAllMapInstruction
import remex.internal.instruction.PutMapInstruction
import remex.internal.instruction.RandomListInstruction
import remex.internal.instruction.RankOrderedListInstruction
import remex.internal.instruction.RemArithmeticOperationInstruction
import remex.internal.instruction.RemoveAllListInstruction
import remex.internal.instruction.RemoveAtListInstruction
import remex.internal.instruction.RemoveListInstruction
import remex.internal.instruction.RemoveMapInstruction
import remex.internal.instruction.ReplaceAllListInstruction
import remex.internal.instruction.RequireElementListInstruction
import remex.internal.instruction.RequireNotNullRuntimeInstruction
import remex.internal.instruction.RequireRuntimeInstruction
import remex.internal.instruction.ResourceInstruction
import remex.internal.instruction.RetainAllListInstruction
import remex.internal.instruction.ReturnTaskInstruction
import remex.internal.instruction.ReturnValuesTaskInstruction
import remex.internal.instruction.ReversedListInstruction
import remex.internal.instruction.RuntimeInstruction
import remex.internal.instruction.SealedInstruction
import remex.internal.instruction.SetByteArrayInstruction
import remex.internal.instruction.SetListInstruction
import remex.internal.instruction.ShlShiftBitwiseOperationInstruction
import remex.internal.instruction.ShortConversionInstruction
import remex.internal.instruction.ShrShiftBitwiseOperationInstruction
import remex.internal.instruction.ShuffleListInstruction
import remex.internal.instruction.ShuffledListInstruction
import remex.internal.instruction.SizeOperationInstruction
import remex.internal.instruction.SortByDescendingListInstruction
import remex.internal.instruction.SortByListInstruction
import remex.internal.instruction.SplitStringListInstruction
import remex.internal.instruction.StackInstruction
import remex.internal.instruction.StartsWithStringOperationInstruction
import remex.internal.instruction.StreamInstruction
import remex.internal.instruction.StringConversionInstruction
import remex.internal.instruction.SubArithmeticOperationInstruction
import remex.internal.instruction.SubListInstruction
import remex.internal.instruction.SumListInstruction
import remex.internal.instruction.SwitchJumpInstruction
import remex.internal.instruction.SwitchSealedInstruction
import remex.internal.instruction.TakeLastListInstruction
import remex.internal.instruction.TakeListInstruction
import remex.internal.instruction.TaskInstruction
import remex.internal.instruction.ThrowExceptionInstruction
import remex.internal.instruction.TimeInstruction
import remex.internal.instruction.ToJumpInstruction
import remex.internal.instruction.ToListInstruction
import remex.internal.instruction.ToMapInstruction
import remex.internal.instruction.ToSetInstruction
import remex.internal.instruction.UnlockMutexInstruction
import remex.internal.instruction.UshrShiftBitwiseOperationInstruction
import remex.internal.instruction.ValuesMapInstruction
import remex.internal.instruction.VariableInstruction
import remex.internal.instruction.WidenInstruction
import remex.internal.instruction.WindowedListInstruction
import remex.internal.instruction.XorBitwiseOperationInstruction
import remex.internal.instruction.ZipListInstruction
import remex.server.ServerLimits
import remex.server.fault.RegisteredFault
import remex.server.function.ServerFunction
import remex.server.interpreter.RuntimeValue.Numeric
import remex.server.interpreter.RuntimeValue.OfBoolean
import remex.server.interpreter.RuntimeValue.OfByte
import remex.server.interpreter.RuntimeValue.OfChar
import remex.server.interpreter.RuntimeValue.OfDouble
import remex.server.interpreter.RuntimeValue.OfFloat
import remex.server.interpreter.RuntimeValue.OfInt
import remex.server.interpreter.RuntimeValue.OfLong
import remex.server.interpreter.RuntimeValue.OfShort
import remex.server.interpreter.RuntimeValue.OfString
import remex.server.resource.isResource
import remex.stdlib.NoWhenBranchMatchedException
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

// A loop checks whether its task was cancelled every so many iterations, since each check reads
// the job.
private const val JUMPS_PER_CHECK = 256

private const val NO_WHEN_BRANCH = "No branch of a When matched its subject"

/**
 * One task of an invocation: a frame of locals, an operand stack and its catch handlers.
 * The root task starts at the first instruction, launched tasks after their launch instruction.
 * It is the coroutine context element of the coroutine running it, so the lambdas its suspending
 * calls call know which call they come from.
 */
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
    val inPlace: Boolean = false,
    // The task of a direct call, whose function reads its arguments from the message.
    private val direct: Boolean = false
) : AbstractCoroutineContextElement(Task) {

    private val program = invocation.program
    private val host = invocation.host
    private val handlers = ArrayDeque<Handler>()

    private var ended = false
    private var result: RuntimeValue? = null

    // The instruction running, where the throwables it raises come from.
    private var current = 0

    /**
     * The frames of the instruction running, innermost first: it, then those that started the task.
     */
    val frames: List<Int>
        get() = listOf(current) + caller

    /**
     * The job of the coroutine running the task, which a loop checks so it still stops when
     * cancelled.
     */
    var job: Job? = null
        private set

    /**
     * The tasks running before and after this one, which the invocation links, so a measure of
     * memory finds them.
     */
    var older: Task? = null
    var newer: Task? = null

    // The backward jumps left before the loop checks whether the task was cancelled.
    private var untilCheck = 1

    // Whether the instructions are limited, whether new values count, and whether the memory
    // does, like for the invocation.
    private val limited = invocation.limited
    private val counted = invocation.counted
    private val measured = invocation.measured

    // The values of the stack counted as memory, which only a loop that keeps them grows.
    private var grown = 0

    /**
     * What the task left on its stack once it ended, like the result fields of a lambda.
     */
    val remaining: ArrayDeque<RuntimeValue>
        get() = stack

    // A handler jumps to its index with the stack truncated to its depth.
    private class Handler(val index: Int, val depth: Int)

    /**
     * A mutable variable shared with the tasks launched after its declaration.
     * Its id tells the flows sharing it apart from those having their own.
     */
    class Cell(val id: Int, var value: RuntimeValue) {

        // The measure of memory that counted the cell last.
        private var counter: Any? = null

        /**
         * Whether the measure counted the cell already. It is counted from now on.
         */
        fun counted(measure: Any): Boolean = (counter === measure).also { counter = measure }
    }

    // The element this producer emitted last, when its collection steps it. Its run stops there
    // until the collection asks for the next element.
    private var emitted: Element? = null

    fun takeEmitted(): Element? = emitted.also { emitted = null }

    /**
     * Counts what the task holds: its frame, its stack and its handlers.
     */
    fun measure(measure: MemoryMeasure) = measure.task(this, locals, stack, handlers.size)

    // The task, a lambda body or a producer, this one runs in place meanwhile. A suspend lambda
    // called then finds it as its caller through the task of the coroutine.
    private var stepping: Task? = null

    // What the functions it calls write their results with, made at its first call.
    private var resultWriter: StackLeafWriter? = null

    fun running(): Task = stepping?.running() ?: this

    /**
     * Runs the block, which runs this task, for its caller: a lambda body for the task whose call
     * calls it, a producer for the task collecting it. From the very coroutine of the caller,
     * where nothing else runs meanwhile, it runs in place, which costs no new coroutine. From any
     * other, like one a service function launched, it runs with this task in its context, on the
     * invocation dispatcher. The block gets the job the task stops with. A caller that knows the
     * job of the current coroutine gives it. Inline, so a step of a producer costs no lambda.
     */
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

    /**
     * The collection of this producer stopped, so its emit fails with the cancellation. A finally
     * block runs, then the task goes on, or the cancellation leaves it.
     */
    fun stop(cause: CancellationException) = recover(cause)

    // A task inside more tasks than its session allows fails before it runs.
    init {
        if (caller.size > invocation.limits.depth) {
            throw LimitExceededException(ServerLimits::depth.name)
        }
    }

    /**
     * Runs until the task ends or returns, or until the end of the program.
     * A stepped producer runs under the job of its consumer, which stops it when cancelled.
     */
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
        if (!limited) {
            return runSteps()
        }

        // The functions it calls spend from the budget of its invocation. Restoring the previous
        // one serves the steps that a lambda interrupted, and leaves none behind for the next
        // invocation on the thread.
        return invocation.markedRunning { runSteps() }
    }

    private fun runSteps(): Instruction? {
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
        is ResourceInstruction -> false
    }

    // Runs an instruction that may suspend.
    @Suppress("ConvertLongToDuration")
    private suspend fun suspending(instruction: Instruction) {
        when (instruction) {
            is CallInstruction -> call(instruction)
            is ToListInstruction -> toList()
            is EchoRuntimeInstruction -> host.echo(pop().asString())
            is JoinTaskInstruction -> invocation.task(pop()).join()
            is AwaitTaskInstruction -> push(invocation.task(pop()).await() ?: Null)
            is AwaitValuesTaskInstruction -> pushValues(invocation.task(pop()).await(), instruction)
            is AwaitTimeoutTaskInstruction -> awaitTimeout()
            is LockMutexInstruction -> resolve<Mutex>(pop()).lock(owner = this)
            is DelayTimeInstruction -> delay(pop().asLong())
            is DelayDurationTimeInstruction -> delay(popDuration())
            is EmitStreamInstruction -> emit(instruction)
            is OpenStreamInstruction -> open()
            is NextStreamInstruction -> next(instruction)
            is CloseStreamInstruction -> close()
            is CloseResourceInstruction -> closeResource()
            else -> error("${instruction::class.simpleName} never suspends")
        }
    }

    private fun executeVariable(instruction: VariableInstruction): Boolean {
        when (instruction) {
            is ConstantLoadVariableInstruction -> push(constant(instruction.index))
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
            is AddArithmeticOperationInstruction -> binary(RuntimeValue::plus)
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
            is NotLogicalOperationInstruction -> push(OfBoolean(!pop().asBoolean()))

            is EqComparisonOperationInstruction -> binary { left, right ->
                OfBoolean(equal(left, right))
            }

            is NeqComparisonOperationInstruction -> binary { left, right ->
                OfBoolean(!equal(left, right))
            }

            is LtComparisonOperationInstruction -> compare { it < 0 }
            is LteComparisonOperationInstruction -> compare { it <= 0 }
            is GtComparisonOperationInstruction -> compare { it > 0 }
            is GteComparisonOperationInstruction -> compare { it >= 0 }
            is ContainsComparisonOperationInstruction -> contains(untilEnd = false)
            is ContainsUntilComparisonOperationInstruction -> contains(untilEnd = true)

            is OrderedComparisonOperationInstruction -> {
                val order = host.order(instruction.key)
                push(OfInt(order.compare(OperandReader(stack, host.tables))))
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

            is ConcatStringOperationInstruction -> {
                val other = pop().text()
                val receiver = pop().asString()

                invocation.limits.checkLength(receiver.length.toLong() + other.length)
                allocate { textBytes(receiver.length + other.length) }
                push(OfString(receiver + other))
            }

            is ContainsStringOperationInstruction -> text { receiver, other ->
                invocation.searched(receiver, other.length).contains(other, instruction.ignoreCase)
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
                pushText(text(OperandReader(stack, host.tables)))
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
            is LastListInstruction -> push(invocation.handle(walked(pop()).last()))
            is FirstOrNullListInstruction -> push(handleOrNull(elements(pop()).firstOrNull()))
            is LastOrNullListInstruction -> push(handleOrNull(walked(pop()).lastOrNull()))

            is GetOrNullListInstruction -> {
                val index = pop().asInt()
                push(handleOrNull(walked(pop()).elementAtOrNull(index)))
            }

            is IndexOfListInstruction -> indexOf(instruction.fields, last = false)
            is LastIndexOfListInstruction -> indexOf(instruction.fields, last = true)

            is ContainsListInstruction -> {
                val element = element(instruction.fields)
                push(OfBoolean(element in scanned(pop())))
            }

            is SubListInstruction -> {
                val end = pop().asInt()
                val start = pop().asInt()
                push(invocation.view(list(pop()).subList(start, end)))
            }

            is PlusListInstruction -> {
                val other = elements(pop())
                push(invocation.handle(collection(pop()) { it + other }))
            }

            is PlusElementListInstruction -> {
                val element = stored(instruction.fields)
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
                val receiver = pop()

                invocation.spend(size(receiver))
                push(OfBoolean(receiver.asHandle() == other))
            }

            is ToSetInstruction -> push(invocation.handle(LinkedHashSet(elements(pop()))))
            is CopyListInstruction -> push(invocation.handle(ArrayList(elements(pop()))))

            is SetListInstruction -> {
                val element = stored(instruction.fields)
                val index = pop().asInt()
                push(invocation.handle(invocation.mutableList(pop()).set(index, element)))
            }

            is AddListInstruction -> {
                val element = stored(instruction.fields)
                growing(invocation.mutableList(pop())).add(element)
            }

            is AddSetInstruction -> {
                val element = stored(instruction.fields)
                val collection = invocation.mutableCollection(pop())
                push(OfBoolean(growing(collection, each = slotOf(collection)).add(element)))
            }

            // Inserting moves the elements after it.
            is InsertListInstruction -> {
                val element = stored(instruction.fields)
                val index = pop().asInt()
                val list = growing(invocation.mutableList(pop()))

                invocation.spend(list.size)
                list.add(index, element)
            }

            is RemoveListInstruction -> {
                val element = element(instruction.fields)
                val collection = invocation.mutableCollection(pop())

                scan(collection)
                push(OfBoolean(collection.remove(element)))
            }

            is RemoveAtListInstruction -> {
                val index = pop().asInt()
                val list = invocation.mutableList(pop())

                invocation.spend(list.size)
                push(invocation.handle(list.removeAt(index)))
            }

            // The elements are copied first, so a collection may add itself.
            is AddAllListInstruction -> {
                val other = elements(pop()).toList()
                val target = invocation.mutableCollection(pop())
                val collection = growing(target, other.size, slotOf(target))

                push(OfBoolean(collection.addAll(other)))
            }

            is RemoveAllListInstruction -> {
                val other = elements(pop()).toHashSet()
                val collection = invocation.mutableCollection(pop())

                invocation.spend(collection.size + other.size)
                push(OfBoolean(collection.removeAll(other)))
            }

            is RetainAllListInstruction -> {
                val other = elements(pop()).toHashSet()
                val collection = invocation.mutableCollection(pop())

                invocation.spend(collection.size + other.size)
                push(OfBoolean(collection.retainAll(other)))
            }

            is ClearListInstruction -> when (val handle = pop().asHandle()) {
                is MutableMap<*, *> -> handle.clear()
                is MutableCollection<*> -> handle.clear()
                else -> invalid("The handle is not a mutable collection")
            }

            is FillListInstruction -> {
                val element = stored(instruction.fields)
                val list = invocation.mutableList(pop())

                invocation.spend(list.size)
                list.fill(element)
            }

            // The elements are copied first, so a list may replace itself.
            is ReplaceAllListInstruction -> {
                val other = elements(pop()).toList()
                val list = invocation.mutableList(pop())

                if (other.size != list.size) {
                    invalid("A list is replaced by as many elements as it holds")
                }

                invocation.spend(list.size)

                other.forEachIndexed { index, element ->
                    list[index] = element
                }
            }

            is SortByListInstruction -> sortBy(descending = false)
            is SortByDescendingListInstruction -> sortBy(descending = true)
            is RankOrderedListInstruction -> rank(instruction)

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

            // A list looks for each element of the other through all of its own.
            is ContainsAllListInstruction -> {
                val other = elements(pop())
                val elements = elements(pop())
                val steps = other.size.toLong() * if (elements is Set<*>) 1 else elements.size

                invocation.spend(minOf(steps, Int.MAX_VALUE.toLong()).toInt())
                push(OfBoolean(elements.containsAll(other)))
            }

            is DistinctByListInstruction -> {
                val keys = list(pop())
                val seen = HashSet<Element>()

                invocation.spend(keys.size)

                val elements = elements(pop()).filterIndexedTo(ArrayList()) { index, _ ->
                    seen.add(keys[index])
                }

                push(invocation.handle(elements))
            }

            is IntersectListInstruction -> {
                val other = elements(pop()).toHashSet()
                val elements = elements(pop())

                invocation.spend(elements.size + other.size)
                push(invocation.handle(elements.filterTo(LinkedHashSet()) { it in other }))
            }

            // Each pair is an element of its own.
            is ZipListInstruction -> {
                val other = elements(pop())
                val elements = elements(pop())

                allocate { bytes(minOf(elements.size, other.size), ELEMENT_BYTES) }
                push(invocation.handle(elements.zip(other, ::entryOf)))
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
            is RandomListInstruction -> push(invocation.handle(walked(pop()).random()))

            is ShuffleListInstruction -> {
                val list = invocation.mutableList(pop())

                invocation.spend(list.size)
                list.shuffle()
            }

            // The elements are copied first, so a list may insert itself. Inserting moves the
            // elements after them.
            is InsertAllListInstruction -> {
                val other = elements(pop()).toList()
                val index = pop().asInt()
                val list = growing(invocation.mutableList(pop()), other.size)

                invocation.spend(list.size)
                push(OfBoolean(list.addAll(index, other)))
            }

            is SumListInstruction -> {
                val start = pop()
                push(sum(start, elements(pop())))
            }

            is JoinToStringListInstruction -> joinToString()
            is WidenInstruction -> push(invocation.widened(pop(), instruction.widening))

            is SplitStringListInstruction -> {
                val limit = pop().asInt()
                val ignoreCase = pop().asBoolean()
                val delimiters = invocation.elements(pop()).map { it.leaves.single().text() }
                val text = pop().asString()
                val longest = delimiters.maxOfOrNull { it.length } ?: 0
                val searched = invocation.searched(text, longest)
                val separators = delimiters.toTypedArray()

                // A text cut between all its chars gives two parts more than its length.
                val parts = if (text.length + 2L <= invocation.limits.collectionSize) {
                    searched.split(*separators, ignoreCase = ignoreCase, limit = limit).asSequence()
                } else {
                    searched.splitToSequence(*separators, ignoreCase = ignoreCase, limit = limit)
                }

                push(texts(text, parts))
            }

            is LinesStringListInstruction -> {
                val text = pop().asString()
                push(texts(text, text.lineSequence()))
            }

            is CharsStringListInstruction -> {
                val text = pop().asString()
                invocation.limits.checkSize(text.length)

                val chars = text.mapTo(ArrayList(text.length)) { leafElement(OfChar(it)) }
                push(invocation.handle(chars))
            }

            is CreateByteArrayInstruction -> {
                val size = pop().asInt()

                invocation.limits.checkSize(size)
                allocate { arrayBytes(size) }
                push(RuntimeValue.OfByteArray(ByteArray(size)))
            }

            is SetByteArrayInstruction -> {
                val value = pop().asByte()
                val index = pop().asInt()
                pop().asByteArray()[index] = value
            }

            is BytesListInstruction -> {
                val bytes = pop().asByteArray()
                val elements = bytes.mapTo(ArrayList(bytes.size)) { leafElement(OfByte(it)) }

                push(invocation.handle(elements))
            }
        }

        return true
    }

    private fun executeMap(instruction: MapInstruction): Boolean {
        when (instruction) {
            is CreateMapInstruction -> createMap(instruction)

            // Each entry makes a key and a value of its own.
            is ToMapInstruction -> {
                val fields = instruction.keyFields.toInt()
                val elements = elements(pop())

                allocate { bytes(elements.size, 2 * ELEMENT_BYTES) }
                push(invocation.handle(elements.toElementMap(fields)))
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
                val map = map(pop())

                invocation.spend(map.size)
                push(OfBoolean(map.containsValue(value)))
            }

            is KeysMapInstruction -> push(invocation.view(map(pop()).keys))
            is ValuesMapInstruction -> push(invocation.view(map(pop()).values))

            is EntriesMapInstruction -> {
                val fields = instruction.keyFields.toInt()

                val entries = when (val map = map(pop())) {
                    is MutableMap<Element, Element> -> MutableEntrySet(map, fields)
                    else -> EntrySet(map, fields)
                }

                push(invocation.view(entries))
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
                val key = stored(instruction.keyFields)
                val value = stored(instruction.valueFields)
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

                invocation.spend(keys.size)
                entries.keys.removeAll(keys)
                push(invocation.handle(entries))
            }

            is PutMapInstruction -> {
                val key = stored(instruction.keyFields)
                val value = stored(instruction.valueFields)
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
                push(invocation.handle(SealedValue(instruction.case, stored(instruction.fields))))

            is CaseSealedInstruction -> case(instruction)
            is SwitchSealedInstruction -> switch(instruction)
        }

        return true
    }

    private fun executeException(instruction: ExceptionInstruction): Boolean {
        when (instruction) {
            is CatchEnterExceptionInstruction -> {
                allocate { OBJECT_BYTES }
                handlers.addLast(Handler(instruction.handlerInstructionIndex.toInt(), stack.size))
            }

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

            // Raised as its fault, since Kotlin hides its own exception on Native and Wasm.
            is NoWhenBranchRuntimeInstruction -> {
                val match = host.match(NoWhenBranchMatchedException(NO_WHEN_BRANCH))
                raise(RuntimeThrowable.Fault(match, cause = null))
            }

            is EchoRuntimeInstruction -> return false
        }

        return true
    }

    private fun executeTask(instruction: TaskInstruction): Boolean {
        when (instruction) {
            is LaunchTaskInstruction -> {
                allocate { TASK_BYTES + frameBytes(locals.size) }

                val task = Task(invocation, next, locals.copyOf(), caller = frames)
                push(invocation.launch(task, instruction.supervised))
                next = instruction.endIndex.toInt()
            }

            is EndTaskInstruction -> ended = true

            is ReturnTaskInstruction -> {
                result = pop()
                ended = true
            }

            is ReturnValuesTaskInstruction -> {
                result = invocation.handle(stored(instruction.count))
                ended = true
            }

            is JoinTaskInstruction,
            is AwaitTaskInstruction,
            is AwaitValuesTaskInstruction,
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

            is ImportCallbackLambdaInstruction ->
                push(invocation.handle(invocation.clientCallback(instruction.callback)))
        }

        return true
    }

    // A resource names no service, so the failure of its close tries the faults of every one.
    private suspend fun closeResource() {
        val resource = pop().asHandle()

        if (!resource.isResource()) {
            invalid("Expected a resource, found another handle")
        }

        try {
            invocation.close(resource)
        } catch (cause: CancellationException) {
            throw cause
        } catch (cause: Throwable) {
            raise(RuntimeThrowable.Kotlin(cause, EVERY_SERVICE))
        }
    }

    // The values go back on the stack as the task popped them, the first one on top. It does not
    // suspend itself, so that waiting for the task keeps no frame of its own.
    private fun pushValues(result: RuntimeValue?, instruction: AwaitValuesTaskInstruction) {
        val values = ((result as? RuntimeValue.OfHandle)?.value as? Element)?.leaves

        if (values?.size != instruction.count.toInt()) {
            invalid("The task did not end with ${instruction.count} values")
        }

        for (index in values.indices.reversed()) {
            push(values[index])
        }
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

    // Counts a new value like the invocation, which a server without limits skips.
    private inline fun allocate(bytes: () -> Int) {
        if (counted) {
            invocation.count(bytes())
        }
    }

    private fun pushText(text: String) {
        invocation.limits.checkLength(text.length.toLong())
        allocate { textBytes(text.length) }
        push(OfString(text))
    }

    // A byte array is mutable, so each load of a literal gets its own copy.
    private fun constant(index: Short): RuntimeValue = when (val value = program.constant(index)) {
        is RuntimeValue.OfByteArray -> {
            allocate { arrayBytes(value.value.size) }
            RuntimeValue.OfByteArray(value.value.copyOf())
        }

        else -> value
    }

    // A collection the program grows, checked and counted before it does. Each element takes a
    // slot of a list unless told.
    private fun <C : Collection<*>> growing(collection: C, by: Int = 1, each: Int = SLOT_BYTES): C {
        invocation.limits.checkSize(collection.size + by)
        allocate { bytes(by, each) }
        return collection
    }

    // A list holds its elements in slots, a set in entries.
    private fun slotOf(collection: Collection<*>): Int =
        if (collection is List<*>) SLOT_BYTES else ENTRY_BYTES

    private fun <M : Map<*, *>> growing(map: M, by: Int = 1): M {
        invocation.limits.checkSize(map.size + by)
        allocate { bytes(by, ENTRY_BYTES) }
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
        binary { left, right ->
            OfBoolean(test(left.compareTo(right)))
        }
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

        call(instruction, function, alone = true) { arguments, results ->
            function.call(arguments, results)
        }

        return true
    }

    private suspend fun call(instruction: CallInstruction) {
        val function = host.function(instruction.namespace, instruction.identifier)

        call(instruction, function, alone = inPlace) { arguments, results ->
            when (function) {
                is Suspend -> function.call(arguments, results)
                is Blocking -> function.call(arguments, results, BlockingCallImpl(this))
                is Regular -> function.call(arguments, results)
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
        function: ServerFunction,
        alone: Boolean,
        call: (arguments: LeafReader, results: StackLeafWriter) -> Unit
    ) {
        val streams = CallStreams(invocation, this)

        val arguments = if (direct) {
            host.arguments(function.unknownInputs)
        } else {
            CallReader(stack, streams, function.unknownInputs)
        }

        val results = resultWriter
            ?: StackLeafWriter(stack, invocation).also { resultWriter = it }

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

        val fault = host.fault(namespace, identifier) as? RegisteredFault.Concrete
            ?: invalid("Fault $identifier of service $namespace is abstract")

        val model = fault.read(OperandReader(stack, host.tables))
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
        allocate { OBJECT_BYTES + frameBytes(locals.size) }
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

        allocate { OBJECT_BYTES + frameBytes(locals.size) }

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

        allocate { elementBytes(fields) }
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
    // without suspension point. A loop that keeps values on its stack, which only a forged
    // program does, counts them as memory at each turn.
    private fun jumpTo(target: Int) {
        if (target <= current) {
            if (measured && stack.size > grown) {
                grew()
            }

            if (--untilCheck == 0) {
                untilCheck = JUMPS_PER_CHECK
                job?.ensureActive()
            }
        }

        next = target
    }

    private fun grew() {
        invocation.count(bytes(stack.size - grown, SLOT_BYTES))
        grown = stack.size
    }

    ///////////////////////////////////////////////////////////////////////////
    // Lists
    ///////////////////////////////////////////////////////////////////////////

    private fun list(handle: RuntimeValue): List<Element> = invocation.list(handle)

    private fun elements(handle: RuntimeValue): Elements = invocation.elements(handle)

    // A search through a collection spends an instruction per element. A set finds an element
    // by its hash. A list is tried first, since a type check that fails costs more.
    private fun scan(elements: Collection<*>) {
        if (elements is List<*> || elements !is Set<*>) {
            invocation.spend(elements.size)
        }
    }

    private fun scanned(handle: RuntimeValue): Elements = elements(handle).also(::scan)

    // A step to an element walks to it, except in a list, which reaches it directly.
    private fun walked(handle: RuntimeValue): Elements = elements(handle).also { elements ->
        if (elements !is List<*>) {
            invocation.spend(elements.size)
        }
    }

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
        is OfHandle -> invocation.handle(walked(value).elementAt(index))
        else -> value.get(index)
    }

    private fun handleOrNull(element: Element?): RuntimeValue =
        element?.let(invocation::handle) ?: Null

    // Pops an element given as an operand, its first field on top.
    // A stable sort of the elements by the first field of their keys.
    private fun sortBy(descending: Boolean) {
        val keys = list(pop())
        val elements = elements(pop()).toList()

        invocation.spend(elements.size)

        val ascending = Comparator<Int> { left, right ->
            compareKeys(keys[left], keys[right])
        }

        // Not Comparator.reversed, a Java member that Android lacks before API 24.
        val reversed = Comparator<Int> { left, right ->
            ascending.compare(right, left)
        }

        val order = elements.indices.sortedWith(if (descending) reversed else ascending)

        push(invocation.handle(order.mapTo(ArrayList(elements.size), elements::get)))
    }

    private val Element.key: RuntimeValue
        get() = leaves.first()

    // Each value read from its leaves, the first one on top, after its presence for an optional
    // one. A null one has no rank.
    private fun rank(instruction: RankOrderedListInstruction) {
        val order = host.order(instruction.key)
        val elements = list(pop())

        invocation.spend(elements.size)

        val transfers = elements.map { element ->
            val leaves = if (instruction.optional) element.leaves.drop(1) else element.leaves
            val absent = instruction.optional && element.key is Null

            if (absent) null else LeavesReader(leaves, host.tables)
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

        invocation.spend(keys.size)

        for (index in 1 until keys.size) {
            val order = compareKeys(keys[index], keys[best])

            if (if (max) order > 0 else order < 0) {
                best = index
            }
        }

        return best
    }

    // Like Kotlin's sum, in the type of the start value, so that each step adds a primitive.
    // Kotlin has no sumOf for floats.
    private fun sum(start: RuntimeValue, elements: Elements): RuntimeValue {
        val rank = (start as? Numeric ?: invalid("A sum starts from a number")).rank

        invocation.spend(elements.size)

        return when (rank) {
            NumberRank.Int -> OfInt(start.toInt() + elements.sumOf { it.number(rank).toInt() })
            NumberRank.Long -> OfLong(start.toLong() + elements.sumOf { it.number(rank).toLong() })

            NumberRank.Float -> {
                var total = start.toFloat()

                for (element in elements) {
                    total += element.number(rank).toFloat()
                }

                OfFloat(total)
            }

            NumberRank.Double ->
                OfDouble(start.toDouble() + elements.sumOf { it.number(rank).toDouble() })
        }
    }

    // A number no wider than the sum, since Kotlin's sum keeps its type.
    private fun Element.number(rank: NumberRank): Numeric {
        val number = leaves.singleOrNull() as? Numeric

        if (number == null || number.rank.ordinal > rank.ordinal) {
            invalid("A sum adds numbers no wider than its start value")
        }

        return number
    }

    // Like Kotlin's joinToString. The length is checked at each part, so a text too long fails
    // before it is built.
    private fun joinToString() {
        val truncated = pop().asString()
        val limit = pop().asInt()
        val postfix = pop().asString()
        val prefix = pop().asString()
        val separator = pop().asString()
        val handle = pop()
        val entries = handle.asHandle() is Map<*, *>
        val elements = elements(handle)
        var length = prefix.length.toLong() + postfix.length
        var parts = 0

        invocation.spend(elements.size)

        val text = elements.joinToString(
            separator = separator,
            prefix = prefix,
            postfix = postfix,
            limit = limit,
            truncated = truncated
        ) { element ->
            val part = element.text(entry = entries)

            if (parts++ > 0) {
                length += separator.length
            }

            length += part.length
            invocation.limits.checkLength(length)
            part
        }

        pushText(text)
    }

    // A builtin as its text, or an entry of a map as its key=value.
    private fun Element.text(entry: Boolean): String {
        val leaves = leaves

        return when {
            !entry && leaves.size == 1 -> leaves[0].text()
            entry && leaves.size == 2 -> leaves[0].text() + "=" + leaves[1].text()
            else -> invalid("A joined element is a builtin or a map entry of builtins")
        }
    }

    // An element of a single leaf, like a String of a split, kept in a collection.
    private fun leafElement(value: RuntimeValue): Element {
        allocate { elementBytes(1) }
        return Element(listOf(value))
    }

    // The parts of a text, each a new string. Their chars, at most those of the text, count once.
    // They are checked as they come, so a text cut in more parts than a list holds fails before
    // it is cut whole.
    private fun texts(text: String, parts: Sequence<String>): RuntimeValue {
        val texts = ArrayList<Element>()

        allocate { bytes(text.length, 2) }

        for (part in parts) {
            invocation.limits.checkSize(texts.size + 1)
            texts += Element(listOf(OfString(part)))
        }

        allocate { bytes(texts.size, elementBytes(1) + OBJECT_BYTES) }
        return invocation.handle(texts)
    }

    // An element holding a list, like a chunk.
    private fun nested(elements: List<Element>): Element = leafElement(invocation.handle(elements))

    // The entries were pushed in order, each a key then a value. A repeated key keeps its first
    // place and takes the last value.
    private fun createMap(instruction: CreateMapInstruction) {
        val entryFields = (instruction.keyFields + instruction.valueFields).toShort()
        val pushed = List(instruction.size.toInt()) { element(entryFields) }.asReversed()

        allocate { bytes(pushed.size, 2 * ELEMENT_BYTES + entryFields * LEAF_BYTES) }
        push(invocation.handle(pushed.toElementMap(instruction.keyFields.toInt())))
    }

    private fun element(fields: Short): Element =
        Element(if (fields.toInt() == 1) listOf(pop()) else List(fields.toInt()) { pop() })

    // An element the program keeps, in a collection or a sealed value, unlike one it looks for.
    private fun stored(fields: Short): Element {
        allocate { elementBytes(fields.toInt()) }
        return element(fields)
    }

    // The elements were pushed in order, so the last one is on top.
    // The list is mutable, as an array built by a program is.
    private fun createList(instruction: CreateListInstruction) {
        val size = instruction.size.toInt()

        allocate { bytes(size, elementBytes(instruction.fields.toInt())) }

        val elements = MutableList(size) { element(instruction.fields) }
        elements.reverse()
        push(invocation.handle(elements))
    }

    private fun indexOf(fields: Short, last: Boolean) {
        val element = element(fields)
        val elements = list(pop())

        invocation.spend(elements.size)

        val index = if (last) elements.lastIndexOf(element) else elements.indexOf(element)

        push(OfInt(index))
    }

    // Collects the whole flow, closing the collection on every way out. The size is checked at
    // each element, so a flow that never ends fails at the limit. The list stays on the stack
    // meanwhile, where a measure of memory finds it.
    private suspend fun toList() {
        val collection = invocation.open(invocation.source(pop()), this)
        val elements = ArrayList<Element>()

        push(RuntimeValue.OfHandle(elements))

        try {
            while (true) {
                val element = invocation.next(collection, this) ?: break

                invocation.limits.checkSize(elements.size + 1)
                elements += element
            }
        } finally {
            invocation.close(collection, this)
        }

        val _ = pop()
        push(invocation.handle(elements))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object Key : CoroutineContext.Key<Task>
}
