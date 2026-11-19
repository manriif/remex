package shuttle.client.compiler.block

import shuttle.client.compiler.flow.TryImpl
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.DeferredReferenceImpl
import shuttle.client.compiler.reference.JobReferenceImpl
import shuttle.client.compiler.reference.MutexReferenceImpl
import shuttle.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.compiler.reference.first
import shuttle.client.compiler.reference.presentOf
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.Expression
import shuttle.client.dsl.reference.DeferredReference
import shuttle.client.dsl.reference.JobReference
import shuttle.client.dsl.reference.MutexReference
import shuttle.internal.instruction.AwaitTaskInstruction
import shuttle.internal.instruction.AwaitTimeoutTaskInstruction
import shuttle.internal.instruction.CancelTaskInstruction
import shuttle.internal.instruction.CreateMutexInstruction
import shuttle.internal.instruction.DropStackInstruction
import shuttle.internal.instruction.EndTaskInstruction
import shuttle.internal.instruction.JoinTaskInstruction
import shuttle.internal.instruction.LaunchTaskInstruction
import shuttle.internal.instruction.LockMutexInstruction
import shuttle.internal.instruction.NullLiteralInstruction
import shuttle.internal.instruction.ReturnTaskInstruction
import shuttle.internal.instruction.UnlockMutexInstruction
import shuttle.internal.value.ValueType
import shuttle.reference.CompositeReference
import shuttle.reference.OptionalReference
import shuttle.stdlib.DurationMapper
import kotlin.time.Duration

// The tasks a block scope launches, and the mutexes guarding what they share.
internal interface ConcurrentScopeImpl<R : Any> : ScopeContext<R> {

    private fun launchTask(
        name: String,
        type: ValueType.JobHandle,
        supervised: Boolean,
        body: (taskBlock: Block<Nothing>) -> Unit
    ): LocalVariable<Int> {
        val endLabel = scopeBlock.label("${name}_end")
        scopeBlock.addInstruction { LaunchTaskInstruction(endLabel.index, supervised) }

        body(scopeBlock.task(name))
        endLabel.place()

        val handle = scopeBlock.variables.createLocal(name, type, temporary = true)
        handle.store(scopeBlock)

        return handle
    }

    override fun Launch(
        supervised: Boolean,
        body: BlockScope<Nothing>.() -> Unit
    ): JobReference = notClosed {
        val handle = launchTask("launch", OfJob, supervised) { block ->
            block.scoped(body)
            block.addInstruction(EndTaskInstruction)
        }

        JobReferenceImpl(handle)
    }

    override fun <T : Any> Async(
        supervised: Boolean,
        body: BlockScope<T>.() -> T
    ): DeferredReference<T> = notClosed {
        val (handle, result) = asyncTask(supervised, body)
        DeferredReferenceImpl(handle, result)
    }

    // A task whose body gives a value, or returns it early. The leaves of the value go through
    // cells the task shares with this scope. Their number is only known once the body is built,
    // so the cells are declared after it, then the code jumps back to launch the task.
    private fun <T : Any> asyncTask(
        supervised: Boolean,
        body: BlockScope<T>.() -> T
    ): Pair<LocalVariable<Int>, T?> {
        val cellsLabel = scopeBlock.label("async_cells")
        val launchLabel = scopeBlock.label("async_launch")
        val launchedLabel = scopeBlock.label("async_launched")
        val interceptor = ResultInterceptor<T>(scopeBlock.variables)

        scopeBlock.jump(cellsLabel)
        launchLabel.place()

        val handle = launchTask("async", OfDeferred, supervised) { block ->
            val returnLabel = block.label("async_return")
            val bodyBlock = block.child("body", interceptor, returnLabel)

            bodyBlock.scoped(body).onSuccess { value -> interceptor.intercept(bodyBlock, value) }
            returnLabel.place()

            Literal(true).referenceImpl.operand.emit(block)
            block.addInstruction(ReturnTaskInstruction)
        }

        scopeBlock.jump(launchedLabel)
        cellsLabel.place()

        // A body that never gives a value, like one that always throws, has no cells.
        val result = interceptor.result

        interceptor.cells.forEach { cell ->
            scopeBlock.addInstruction(NullLiteralInstruction)
            cell.declare(scopeBlock)
        }

        scopeBlock.jump(launchLabel)
        launchedLabel.place()

        return handle to result
    }

    override fun JobReference.Join() = notClosed {
        referenceImpl.operand.emit(scopeBlock)
        scopeBlock.addInstruction(JoinTaskInstruction)
    }

    override fun JobReference.Cancel() = notClosed {
        referenceImpl.operand.emit(scopeBlock)
        scopeBlock.addInstruction(CancelTaskInstruction)
    }

    override fun JobReference.CancelAndJoin() = notClosed {
        Cancel()
        Join()
    }

    // The task returns true, its value is in the cells. A task that never gives a value always
    // fails, so nothing runs after its Await, like after a Kotlin call returning Nothing.
    override fun <T> DeferredReference<T>.Await(): T = notClosed {
        operand.emit(scopeBlock)
        scopeBlock.addInstruction(AwaitTaskInstruction)
        scopeBlock.addInstruction(DropStackInstruction)

        result ?: throw UnreachableBlockInterruption(scopeBlock.frame)
    }

    override fun Mutex(): MutexReference = notClosed {
        val handle = scopeBlock.variables.createLocal("mutex", ValueType.OfMutex, temporary = true)

        scopeBlock.addInstruction(CreateMutexInstruction)
        handle.store(scopeBlock)

        MutexReferenceImpl(handle)
    }

    override fun MutexReference.Lock() = notClosed {
        referenceImpl.operand.emit(scopeBlock)
        scopeBlock.addInstruction(LockMutexInstruction)
    }

    override fun MutexReference.Unlock() = notClosed {
        referenceImpl.operand.emit(scopeBlock)
        scopeBlock.addInstruction(UnlockMutexInstruction)
    }

    override fun <T> MutexReference.WithLock(
        body: BlockScope<R>.() -> T
    ): Expression<T> = notClosed {
        val mutex = this
        mutex.Lock()
        TryImpl(scopeBlock.child("with_lock")) { it.scoped(body) }.Finally { mutex.Unlock() }
    }

    // A supervised task, so its failure reaches the awaiting task like in withTimeoutOrNull.
    // The task returns true, or the await gives null when the timeout runs out first.
    override fun <T : Any> WithTimeoutOrNull(
        timeout: CompositeReference<Duration, DurationMapper>,
        body: BlockScope<T>.() -> T
    ): OptionalReference<T> = notClosed {
        val (handle, result) = asyncTask(supervised = true, body)
        val type = ValueType.nullable(BuiltinType.Boolean.valueType)
        val completed = scopeBlock.variables.createLocal("timeout", type, temporary = true)

        handle.emit(scopeBlock)
        emitDuration(timeout)
        scopeBlock.addInstruction(AwaitTimeoutTaskInstruction)
        completed.store(scopeBlock)

        // A task that never gives a value is absent with the shape of no value, like Unit.
        @Suppress("UNCHECKED_CAST")
        presentOf(completed, result ?: Unit as T)
    }
}
