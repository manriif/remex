package shuttle.server.interpreter

import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeoutOrNull
import shuttle.instruction.AbortRuntimeInstruction
import shuttle.instruction.AddArithmeticOperationInstruction
import shuttle.instruction.AndBitwiseOperationInstruction
import shuttle.instruction.AndLogicalOperationInstruction
import shuttle.instruction.AwaitTaskInstruction
import shuttle.instruction.AwaitTimeoutTaskInstruction
import shuttle.instruction.ByteConversionInstruction
import shuttle.instruction.CallInstruction
import shuttle.instruction.CancelTaskInstruction
import shuttle.instruction.CatchEnterExceptionInstruction
import shuttle.instruction.CatchLeaveExceptionInstruction
import shuttle.instruction.CharConversionInstruction
import shuttle.instruction.CheckExceptionInstruction
import shuttle.instruction.CloseResourceInstruction
import shuttle.instruction.CloseStreamInstruction
import shuttle.instruction.CopyListInstruction
import shuttle.instruction.EqualsSetInstruction
import shuttle.instruction.MinusElementListInstruction
import shuttle.instruction.MinusListInstruction
import shuttle.instruction.SetListInstruction
import shuttle.instruction.AddAllListInstruction
import shuttle.instruction.AddAllSetInstruction
import shuttle.instruction.AddListInstruction
import shuttle.instruction.AddSetInstruction
import shuttle.instruction.ClearListInstruction
import shuttle.instruction.SortByDescendingListInstruction
import shuttle.instruction.SortByListInstruction
import shuttle.instruction.CreateMapInstruction
import shuttle.instruction.GetMapInstruction
import shuttle.instruction.KeysMapInstruction
import shuttle.instruction.ValuesMapInstruction
import shuttle.instruction.PutAllMapInstruction
import shuttle.instruction.PutMapInstruction
import shuttle.instruction.RemoveMapInstruction
import shuttle.instruction.InsertListInstruction
import shuttle.instruction.RemoveAllListInstruction
import shuttle.instruction.RemoveAtListInstruction
import shuttle.instruction.RemoveListInstruction
import shuttle.instruction.RetainAllListInstruction
import shuttle.instruction.ToSetInstruction
import shuttle.instruction.CreateListInstruction
import shuttle.instruction.EqualsListInstruction
import shuttle.instruction.FirstListInstruction
import shuttle.instruction.FirstOrNullListInstruction
import shuttle.instruction.GetOrNullListInstruction
import shuttle.instruction.IndexOfListInstruction
import shuttle.instruction.LastIndexOfListInstruction
import shuttle.instruction.LastListInstruction
import shuttle.instruction.LastOrNullListInstruction
import shuttle.instruction.PlusElementListInstruction
import shuttle.instruction.PlusListInstruction
import shuttle.instruction.ReversedListInstruction
import shuttle.instruction.SubListInstruction
import shuttle.instruction.ToListInstruction
import shuttle.instruction.ConstantLoadVariableInstruction
import shuttle.instruction.ContainsComparisonOperationInstruction
import shuttle.instruction.ContainsStringOperationInstruction
import shuttle.instruction.ContainsUntilComparisonOperationInstruction
import shuttle.instruction.CreateExceptionInstruction
import shuttle.instruction.CreateMutexInstruction
import shuttle.instruction.DecArithmeticOperationInstruction
import shuttle.instruction.DelayDurationTimeInstruction
import shuttle.instruction.DelayTimeInstruction
import shuttle.instruction.DivArithmeticOperationInstruction
import shuttle.instruction.DoubleConversionInstruction
import shuttle.instruction.DropStackInstruction
import shuttle.instruction.DupStackInstruction
import shuttle.instruction.EchoRuntimeInstruction
import shuttle.instruction.ElapsedTimeInstruction
import shuttle.instruction.EmitStreamInstruction
import shuttle.instruction.EndTaskInstruction
import shuttle.instruction.EndsWithStringOperationInstruction
import shuttle.instruction.EqComparisonOperationInstruction
import shuttle.instruction.FloatConversionInstruction
import shuttle.instruction.GetOperationInstruction
import shuttle.instruction.GtComparisonOperationInstruction
import shuttle.instruction.GteComparisonOperationInstruction
import shuttle.instruction.IfFalseJumpInstruction
import shuttle.instruction.IfNotNullJumpInstruction
import shuttle.instruction.IfNullJumpInstruction
import shuttle.instruction.IfTrueJumpInstruction
import shuttle.instruction.ImportCollectorStreamInstruction
import shuttle.instruction.ImportNestedStreamInstruction
import shuttle.instruction.ImportStreamInstruction
import shuttle.instruction.IncArithmeticOperationInstruction
import shuttle.instruction.Instruction
import shuttle.instruction.IntConversionInstruction
import shuttle.instruction.IsActiveTaskInstruction
import shuttle.instruction.IsCancelledTaskInstruction
import shuttle.instruction.IsCompletedTaskInstruction
import shuttle.instruction.IsNotNullComparisonOperationInstruction
import shuttle.instruction.IsNullComparisonOperationInstruction
import shuttle.instruction.JoinTaskInstruction
import shuttle.instruction.JumpInstruction
import shuttle.instruction.LaunchTaskInstruction
import shuttle.instruction.LocalDeclareVariableInstruction
import shuttle.instruction.LocalLoadVariableInstruction
import shuttle.instruction.LocalPullVariableInstruction
import shuttle.instruction.LocalPushVariableInstruction
import shuttle.instruction.LocalStoreVariableInstruction
import shuttle.instruction.LockMutexInstruction
import shuttle.instruction.LongConversionInstruction
import shuttle.instruction.LtComparisonOperationInstruction
import shuttle.instruction.LteComparisonOperationInstruction
import shuttle.instruction.MarkTimeInstruction
import shuttle.instruction.MulArithmeticOperationInstruction
import shuttle.instruction.NegArithmeticOperationInstruction
import shuttle.instruction.NeqComparisonOperationInstruction
import shuttle.instruction.NextStreamInstruction
import shuttle.instruction.NotBitwiseOperationInstruction
import shuttle.instruction.NotLogicalOperationInstruction
import shuttle.instruction.NullLiteralInstruction
import shuttle.instruction.OpenStreamInstruction
import shuttle.instruction.OrBitwiseOperationInstruction
import shuttle.instruction.OrLogicalOperationInstruction
import shuttle.instruction.ProduceStreamInstruction
import shuttle.instruction.ProgressionDownToOperationInstruction
import shuttle.instruction.ProgressionOperationInstruction
import shuttle.instruction.ProgressionUntilOperationInstruction
import shuttle.instruction.PullExceptionInstruction
import shuttle.instruction.PullStreamInstruction
import shuttle.instruction.RemArithmeticOperationInstruction
import shuttle.instruction.RequireNotNullRuntimeInstruction
import shuttle.instruction.ReturnTaskInstruction
import shuttle.instruction.ShlShiftBitwiseOperationInstruction
import shuttle.instruction.ShortConversionInstruction
import shuttle.instruction.ShrShiftBitwiseOperationInstruction
import shuttle.instruction.SizeOperationInstruction
import shuttle.instruction.StartsWithStringOperationInstruction
import shuttle.instruction.StringConversionInstruction
import shuttle.instruction.SubArithmeticOperationInstruction
import shuttle.instruction.ThrowExceptionInstruction
import shuttle.instruction.ToJumpInstruction
import shuttle.instruction.UnlockMutexInstruction
import shuttle.instruction.UshrShiftBitwiseOperationInstruction
import shuttle.instruction.XorBitwiseOperationInstruction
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
internal class Task(
    private val invocation: Invocation,
    private var next: Int,
    private val locals: Array<Any?>,
    stack: List<RuntimeValue> = emptyList()
) {

    private val program = invocation.program
    private val host = invocation.host

    private val stack = ArrayDeque(stack)
    private val handlers = ArrayDeque<Handler>()

    private var ended = false
    private var result: RuntimeValue? = null

    // A handler jumps to its index with the stack truncated to its depth.
    private class Handler(val index: Int, val depth: Int)

    // A mutable variable shared with the tasks launched after its declaration.
    private class Cell(var value: RuntimeValue)

    // Runs until the task ends or returns, or until the end of the program.
    suspend fun run(): RuntimeValue? {
        while (!ended && next < program.instructions.size) {
            try {
                execute(program.instructions[next++])
            } catch (cause: InvalidBytecode) {
                throw cause
            } catch (cause: AbortException) {
                throw cause
            } catch (cause: Throwable) {
                recover(cause)
            }
        }

        return result
    }

    // The innermost handler takes the throwable. Without one, it ends the task.
    // A cancellation goes through the handlers too, so finally blocks run.
    private fun recover(cause: Throwable) {
        val throwable = when (cause) {
            is ProgramException -> cause.throwable
            else -> RuntimeThrowable.Kotlin(cause, null)
        }

        val handler = handlers.removeLastOrNull() ?: throw when (cause) {
            is ProgramException, is CancellationException -> cause
            else -> ProgramException(throwable)
        }

        while (stack.size > handler.depth) {
            stack.removeLast()
        }

        stack.addLast(invocation.handle(throwable))
        next = handler.index
    }

    ///////////////////////////////////////////////////////////////////////////
    // Execution
    ///////////////////////////////////////////////////////////////////////////

    private suspend inline fun execute(instruction: Instruction) {
        when (instruction) {
            // Variables
            is ConstantLoadVariableInstruction -> push(program.constants[instruction.index.toInt()])
            is LocalLoadVariableInstruction -> push(load(instruction.index))
            is LocalStoreVariableInstruction -> store(instruction.index, pop())
            is LocalDeclareVariableInstruction -> locals[instruction.index.toInt()] = Cell(pop())

            is LocalPullVariableInstruction ->
                store(instruction.index, host.import(instruction.index))

            is LocalPushVariableInstruction ->
                invocation.export(instruction.index, load(instruction.index))

            // Stack and literals
            DropStackInstruction -> {
                val _ = pop()
            }

            DupStackInstruction -> push(peek())
            NullLiteralInstruction -> push(Null)

            // Control flow
            is JumpInstruction -> jump(instruction)
            AbortRuntimeInstruction -> throw AbortException(pop().asInt())

            RequireNotNullRuntimeInstruction -> if (peek() == Null) {
                throw NullPointerException()
            }

            EchoRuntimeInstruction -> host.echo(pop().asString())
            is CallInstruction -> call(instruction)

            // Arithmetic
            AddArithmeticOperationInstruction -> binary(RuntimeValue::plus)
            SubArithmeticOperationInstruction -> binary(RuntimeValue::minus)
            MulArithmeticOperationInstruction -> binary(RuntimeValue::times)
            DivArithmeticOperationInstruction -> binary(RuntimeValue::div)
            RemArithmeticOperationInstruction -> binary(RuntimeValue::rem)
            NegArithmeticOperationInstruction -> push(pop().negate())
            IncArithmeticOperationInstruction -> push(pop().increment())
            DecArithmeticOperationInstruction -> push(pop().decrement())

            // Bitwise and logical
            AndBitwiseOperationInstruction -> binary(RuntimeValue::and)
            OrBitwiseOperationInstruction -> binary(RuntimeValue::or)
            XorBitwiseOperationInstruction -> binary(RuntimeValue::xor)
            NotBitwiseOperationInstruction -> push(pop().inv())
            ShlShiftBitwiseOperationInstruction -> shift(RuntimeValue::shl)
            ShrShiftBitwiseOperationInstruction -> shift(RuntimeValue::shr)
            UshrShiftBitwiseOperationInstruction -> shift(RuntimeValue::ushr)
            AndLogicalOperationInstruction -> binary(RuntimeValue::and)
            OrLogicalOperationInstruction -> binary(RuntimeValue::or)
            NotLogicalOperationInstruction -> push(OfBoolean(!pop().asBoolean()))

            // Comparison
            EqComparisonOperationInstruction ->
                binary { left, right -> OfBoolean(equal(left, right)) }

            NeqComparisonOperationInstruction ->
                binary { left, right -> OfBoolean(!equal(left, right)) }

            LtComparisonOperationInstruction -> compare { it < 0 }
            LteComparisonOperationInstruction -> compare { it <= 0 }
            GtComparisonOperationInstruction -> compare { it > 0 }
            GteComparisonOperationInstruction -> compare { it >= 0 }
            ContainsComparisonOperationInstruction -> contains(untilEnd = false)
            ContainsUntilComparisonOperationInstruction -> contains(untilEnd = true)
            IsNullComparisonOperationInstruction -> push(OfBoolean(pop() == Null))
            IsNotNullComparisonOperationInstruction -> push(OfBoolean(pop() != Null))

            // Progressions and text
            ProgressionOperationInstruction -> progression(To)
            ProgressionUntilOperationInstruction -> progression(Until)
            ProgressionDownToOperationInstruction -> progression(DownTo)
            SizeOperationInstruction -> push(OfInt(size(pop())))

            GetOperationInstruction -> {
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

            // Conversions
            ByteConversionInstruction -> push(OfByte(pop().toByte()))
            ShortConversionInstruction -> push(OfShort(pop().toShort()))
            IntConversionInstruction -> push(OfInt(pop().toInt()))
            LongConversionInstruction -> push(OfLong(pop().toLong()))
            FloatConversionInstruction -> push(OfFloat(pop().toFloat()))
            DoubleConversionInstruction -> push(OfDouble(pop().toDouble()))
            CharConversionInstruction -> push(OfChar(pop().toChar()))
            StringConversionInstruction -> push(OfString(pop().text()))

            // Exceptions
            is CatchEnterExceptionInstruction ->
                handlers.addLast(Handler(instruction.handlerInstructionIndex.toInt(), stack.size))

            CatchLeaveExceptionInstruction -> handlers.removeLast()

            is CheckExceptionInstruction -> {
                val throwable = invocation.resolve<RuntimeThrowable>(pop())
                val fault = host.fault(instruction.namespace, instruction.identifier)

                push(OfBoolean(throwable.isFault(fault, host)))
            }

            is CreateExceptionInstruction -> create(instruction)

            is PullExceptionInstruction -> {
                val throwable = invocation.resolve<RuntimeThrowable>(pop())
                val fault = host.fault(instruction.namespace, instruction.identifier)

                push(throwable.leaves(fault, host)[instruction.field.toInt()])
            }

            ThrowExceptionInstruction -> throwHandle(pop())

            // Tasks
            is LaunchTaskInstruction -> {
                val task = Task(invocation, next, locals.copyOf())
                push(invocation.launch(task, instruction.supervised))
                next = instruction.endIndex.toInt()
            }

            EndTaskInstruction -> ended = true

            ReturnTaskInstruction -> {
                result = pop()
                ended = true
            }

            JoinTaskInstruction -> invocation.task(pop()).join()
            AwaitTaskInstruction -> push(invocation.task(pop()).await() ?: Null)
            AwaitTimeoutTaskInstruction -> awaitTimeout()
            CancelTaskInstruction -> invocation.task(pop()).cancel()
            IsActiveTaskInstruction -> push(OfBoolean(invocation.task(pop()).isActive))
            IsCompletedTaskInstruction -> push(OfBoolean(invocation.task(pop()).isCompleted))
            IsCancelledTaskInstruction -> push(OfBoolean(invocation.task(pop()).isCancelled))

            // Mutexes, held by tasks, not reentrant
            CreateMutexInstruction -> push(invocation.handle(Mutex()))
            LockMutexInstruction -> invocation.resolve<Mutex>(pop()).lock(owner = this)
            UnlockMutexInstruction -> invocation.resolve<Mutex>(pop()).unlock(owner = this)
            CloseResourceInstruction -> invocation.close(invocation.resolve<AutoCloseable>(pop()))

            // Time, measured on the monotonic source of the server
            MarkTimeInstruction -> push(invocation.handle(TimeSource.Monotonic.markNow()))

            ElapsedTimeInstruction -> invocation.resolve<TimeMark>(pop()).elapsedNow()
                .toComponents { seconds, nanoseconds ->
                    push(OfLong(seconds))
                    push(OfInt(nanoseconds))
                }

            DelayTimeInstruction -> delay(pop().asLong())
            DelayDurationTimeInstruction -> delay(popDuration())

            // Streams
            is ImportStreamInstruction ->
                push(invocation.handle(FlowSource.Client(instruction.stream, parent = null)))

            is ImportNestedStreamInstruction -> importNested(instruction)

            is ImportCollectorStreamInstruction ->
                push(invocation.handle(CollectorTarget.Client(instruction.collector)))

            is ProduceStreamInstruction -> produce(instruction)
            is EmitStreamInstruction -> emit(instruction)
            OpenStreamInstruction -> open()
            NextStreamInstruction -> next()

            is PullStreamInstruction -> pull(instruction)
            CloseStreamInstruction -> close()

            // Lists
            is CreateListInstruction -> createList(instruction)
            ToListInstruction -> toList()
            FirstListInstruction -> push(invocation.handle(list(pop()).first()))
            LastListInstruction -> push(invocation.handle(list(pop()).last()))
            FirstOrNullListInstruction -> push(handleOrNull(list(pop()).firstOrNull()))
            LastOrNullListInstruction -> push(handleOrNull(list(pop()).lastOrNull()))

            GetOrNullListInstruction -> {
                val index = pop().asInt()
                push(handleOrNull(list(pop()).getOrNull(index)))
            }

            is IndexOfListInstruction -> indexOf(instruction.fields, last = false)
            is LastIndexOfListInstruction -> indexOf(instruction.fields, last = true)

            SubListInstruction -> {
                val end = pop().asInt()
                val start = pop().asInt()
                push(invocation.handle(list(pop()).subList(start, end)))
            }

            PlusListInstruction -> {
                val other = list(pop())
                push(invocation.handle(list(pop()) + other))
            }

            is PlusElementListInstruction -> {
                val element = element(instruction.fields)
                push(invocation.handle(list(pop()) + element))
            }

            ReversedListInstruction -> push(invocation.handle(list(pop()).reversed()))

            EqualsListInstruction -> {
                val other = list(pop())
                push(OfBoolean(list(pop()) == other))
            }

            ToSetInstruction -> push(invocation.handle(list(pop()).toMutableSet().toMutableList()))

            EqualsSetInstruction -> {
                val other = list(pop()).toSet()
                push(OfBoolean(list(pop()).toSet() == other))
            }

            MinusListInstruction -> {
                val other = list(pop()).toSet()
                push(invocation.handle(list(pop()) - other))
            }

            is MinusElementListInstruction -> {
                val element = element(instruction.fields)
                push(invocation.handle(list(pop()) - element))
            }

            CopyListInstruction -> push(invocation.handle(list(pop()).toMutableList()))

            is SetListInstruction -> {
                val element = element(instruction.fields)
                val index = pop().asInt()
                push(invocation.handle(invocation.mutableList(pop()).set(index, element)))
            }

            is AddListInstruction -> {
                val element = element(instruction.fields)
                invocation.mutableList(pop()).add(element)
            }

            is AddSetInstruction -> {
                val element = element(instruction.fields)
                val set = invocation.mutableList(pop())
                push(OfBoolean(element !in set && set.add(element)))
            }

            is InsertListInstruction -> {
                val element = element(instruction.fields)
                val index = pop().asInt()
                invocation.mutableList(pop()).add(index, element)
            }

            is RemoveListInstruction -> {
                val element = element(instruction.fields)
                push(OfBoolean(invocation.mutableList(pop()).remove(element)))
            }

            RemoveAtListInstruction -> {
                val index = pop().asInt()
                push(invocation.handle(invocation.mutableList(pop()).removeAt(index)))
            }

            // The elements are copied first, so a list may add itself.
            AddAllListInstruction -> {
                val other = list(pop()).toList()
                push(OfBoolean(invocation.mutableList(pop()).addAll(other)))
            }

            AddAllSetInstruction -> {
                val other = list(pop()).toList()
                val set = invocation.mutableList(pop())
                val present = set.toHashSet()
                push(OfBoolean(set.addAll(other.filter(present::add))))
            }

            RemoveAllListInstruction -> {
                val other = list(pop()).toHashSet()
                push(OfBoolean(invocation.mutableList(pop()).removeAll(other)))
            }

            RetainAllListInstruction -> {
                val other = list(pop()).toHashSet()
                push(OfBoolean(invocation.mutableList(pop()).retainAll(other)))
            }

            ClearListInstruction -> invocation.mutableList(pop()).clear()
            SortByListInstruction -> sortBy(descending = false)
            SortByDescendingListInstruction -> sortBy(descending = true)

            // Maps
            is CreateMapInstruction -> createMap(instruction)

            is GetMapInstruction -> {
                val key = element(instruction.keyFields)
                val fields = instruction.keyFields.toInt()
                push(handleOrNull(list(pop()).firstOrNull { it.key(fields) == key }))
            }

            is KeysMapInstruction -> {
                val fields = instruction.keyFields.toInt()
                push(invocation.handle(list(pop()).mapTo(ArrayList()) { it.key(fields) }))
            }

            is PutMapInstruction -> {
                val entry = element((instruction.keyFields + instruction.valueFields).toShort())
                val entries = invocation.mutableList(pop())
                push(handleOrNull(entries.put(entry, instruction.keyFields.toInt())))
            }

            is RemoveMapInstruction -> {
                val key = element(instruction.keyFields)
                val fields = instruction.keyFields.toInt()
                val entries = invocation.mutableList(pop())
                val index = entries.indexOfFirst { it.key(fields) == key }

                push(handleOrNull(if (index < 0) null else entries.removeAt(index)))
            }

            // The entries are copied first, so a map may put itself.
            is PutAllMapInstruction -> {
                val other = list(pop()).toList()
                val entries = invocation.mutableList(pop())

                other.forEach { entry ->
                    val _ = entries.put(entry, instruction.keyFields.toInt())
                }
            }

            is ValuesMapInstruction -> {
                val fields = instruction.keyFields.toInt()
                push(invocation.handle(list(pop()).mapTo(ArrayList()) { it.value(fields) }))
            }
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

    private suspend fun jump(instruction: JumpInstruction) {
        val jumps = when (instruction) {
            is ToJumpInstruction -> true
            is IfFalseJumpInstruction -> !pop().asBoolean()
            is IfTrueJumpInstruction -> pop().asBoolean()
            is IfNullJumpInstruction -> pop() == Null
            is IfNotNullJumpInstruction -> pop() != Null
        }

        if (jumps) {
            // A loop without suspension point still stops when cancelled.
            currentCoroutineContext().ensureActive()
            next = instruction.index.toInt()
        }
    }

    // A service failure keeps its namespace, so its own faults are tried first.
    // The failure of a stream the function reads, rethrown, stays the program throwable it was.
    private suspend fun call(instruction: CallInstruction) {
        val function = host.function(instruction.namespace, instruction.identifier)
        val streams = CallStreams(invocation)
        val arguments = StackFunctionArgumentReader(stack, streams)
        val results = StackFunctionResultWriter(stack, invocation)

        try {
            when (function) {
                is Regular -> function.call(arguments, results)
                is Suspend -> function.call(arguments, results)
            }
        } catch (cause: CancellationException) {
            throw cause
        } catch (cause: InvalidBytecode) {
            throw cause
        } catch (cause: Throwable) {
            val throwable = streams.failure(cause)
                ?: RuntimeThrowable.Kotlin(cause, instruction.namespace)

            throw ProgramException(throwable)
        } finally {
            streams.end()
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

        val model = fault.read(StackArgumentReader(stack))
        val cause = pop().takeUnless { it == Null }
            ?.let { invocation.resolve<RuntimeThrowable>(it) }

        push(invocation.handle(RuntimeThrowable.Fault(FaultMatch(fault, model), cause)))
    }

    // A rethrown cancellation stays a cancellation.
    private fun throwHandle(handle: RuntimeValue): Nothing {
        val throwable = invocation.resolve<RuntimeThrowable>(handle)

        if (throwable is RuntimeThrowable.Kotlin && throwable.throwable is CancellationException) {
            throw throwable.throwable
        }

        throw ProgramException(throwable)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Streams
    ///////////////////////////////////////////////////////////////////////////

    // Only an element of a client flow has nested flows.
    private fun importNested(instruction: ImportNestedStreamInstruction) {
        val parent = invocation.resolve<Element>(pop()).parent
            ?: invalid("The element is not one of a client flow")

        push(invocation.handle(FlowSource.Client(instruction.stream, parent)))
    }

    // The producer starts with the collector on its stack. Rendezvous, like kotlinx produce.
    private fun produce(instruction: ProduceStreamInstruction) {
        val channel = Channel<Element>()
        val collector = invocation.handle(CollectorTarget.Produced(channel))
        val producer = Task(invocation, next, locals.copyOf(), listOf(collector))

        invocation.produce(producer, channel)
        push(invocation.handle(FlowSource.Produced(channel)))
        next = instruction.endIndex.toInt()
    }

    // Pops the fields, the first one on top, then the collector.
    private suspend fun emit(instruction: EmitStreamInstruction) {
        val leaves = List(instruction.fields.toInt()) { pop() }
        invocation.emit(invocation.resolve<CollectorTarget>(pop()), leaves)
    }

    private suspend fun open() {
        val source = invocation.source(pop())
        push(invocation.handle(invocation.open(source)))
    }

    // Pushes whether there is an element, then the element handle or null.
    private suspend fun next() {
        val element = invocation.next(invocation.resolve<Collection>(pop()))

        push(OfBoolean(element != null))
        push(element?.let(invocation::handle) ?: Null)
    }

    private suspend fun close() {
        invocation.close(invocation.resolve<Collection>(pop()))
    }

    // A null element is the element of an absent value, whose fields are null too.
    private fun pull(instruction: PullStreamInstruction) {
        val element = pop()

        if (element == Null) {
            push(Null)
        } else {
            push(invocation.resolve<Element>(element).leaves[instruction.field.toInt()])
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Lists
    ///////////////////////////////////////////////////////////////////////////

    private fun list(handle: RuntimeValue): List<Element> = invocation.list(handle)

    private fun size(value: RuntimeValue): Int = when (value) {
        is OfHandle -> list(value).size
        else -> value.size()
    }

    private fun get(value: RuntimeValue, index: Int): RuntimeValue = when (value) {
        is OfHandle -> invocation.handle(list(value)[index])
        else -> value.get(index)
    }

    private fun handleOrNull(element: Element?): RuntimeValue =
        element?.let(invocation::handle) ?: Null

    // Pops an element given as an operand, its first field on top.
    // A stable sort of the elements by the first field of their keys.
    private fun sortBy(descending: Boolean) {
        val keys = list(pop())
        val elements = list(pop())
        val ascending = Comparator<Int> { left, right -> keys[left].key.compareTo(keys[right].key) }
        val order = elements.indices.sortedWith(if (descending) ascending.reversed() else ascending)

        push(invocation.handle(order.mapTo(ArrayList(elements.size), elements::get)))
    }

    private val Element.key: RuntimeValue
        get() = leaves.first()

    // The entries were pushed in order, each a key then a value. A repeated key keeps its first
    // place and takes the last value.
    private fun createMap(instruction: CreateMapInstruction) {
        val keyFields = instruction.keyFields.toInt()
        val entryFields = (instruction.keyFields + instruction.valueFields).toShort()
        val pushed = List(instruction.size.toInt()) { element(entryFields) }.asReversed()
        val entries = LinkedHashMap<Element, Element>()

        pushed.forEach { entry -> entries[entry.key(keyFields)] = entry }
        push(invocation.handle(entries.values.toMutableList()))
    }

    // A present key keeps its place and takes the new value. Gives the entry it replaced.
    private fun MutableList<Element>.put(entry: Element, keyFields: Int): Element? {
        val key = entry.key(keyFields)
        val index = indexOfFirst { it.key(keyFields) == key }

        if (index < 0) {
            add(entry)
            return null
        }

        return set(index, entry)
    }

    private fun Element.key(fields: Int): Element = Element(read = { leaves.take(fields) })

    private fun Element.value(fields: Int): Element = Element(read = { leaves.drop(fields) })

    private fun element(fields: Short): Element = Element(List(fields.toInt()) { pop() })


    // The elements were pushed in order, so the last one is on top.
    // The list is mutable, as an array built by a program is.
    private fun createList(instruction: CreateListInstruction) {
        val elements = List(instruction.size.toInt()) { element(instruction.fields) }
        push(invocation.handle(elements.asReversed().toMutableList()))
    }

    private fun indexOf(fields: Short, last: Boolean) {
        val element = element(fields)
        val elements = list(pop())

        val index = if (last) elements.lastIndexOf(element) else elements.indexOf(element)

        push(OfInt(index))
    }

    // Collects the whole flow, closing the collection on every way out.
    private suspend fun toList() {
        val collection = invocation.open(invocation.source(pop()))

        val elements = try {
            buildList {
                while (true) {
                    add(invocation.next(collection) ?: break)
                }
            }
        } finally {
            invocation.close(collection)
        }

        push(invocation.handle(elements))
    }
}
