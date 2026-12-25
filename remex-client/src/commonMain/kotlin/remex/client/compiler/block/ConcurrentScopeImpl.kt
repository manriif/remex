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
package remex.client.compiler.block

import remex.client.compiler.flow.TryImpl
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.DeferredReferenceImpl
import remex.client.compiler.reference.JobReferenceImpl
import remex.client.compiler.reference.MutexReferenceImpl
import remex.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import remex.client.compiler.reference.leavesOf
import remex.client.compiler.reference.mapLeaves
import remex.client.compiler.reference.presentOf
import remex.client.compiler.variable.LocalVariable
import remex.client.dsl.BlockScope
import remex.client.dsl.Expression
import remex.client.dsl.reference.DeferredReference
import remex.client.dsl.reference.JobReference
import remex.client.dsl.reference.MutexReference
import remex.client.toShortChecking
import remex.internal.instruction.AwaitTaskInstruction
import remex.internal.instruction.AwaitTimeoutTaskInstruction
import remex.internal.instruction.AwaitValuesTaskInstruction
import remex.internal.instruction.CancelTaskInstruction
import remex.internal.instruction.CreateMutexInstruction
import remex.internal.instruction.DropStackInstruction
import remex.internal.instruction.EndTaskInstruction
import remex.internal.instruction.Instruction
import remex.internal.instruction.JoinTaskInstruction
import remex.internal.instruction.LaunchTaskInstruction
import remex.internal.instruction.LockMutexInstruction
import remex.internal.instruction.NullLiteralInstruction
import remex.internal.instruction.ReturnTaskInstruction
import remex.internal.instruction.ReturnValuesTaskInstruction
import remex.internal.instruction.UnlockMutexInstruction
import remex.internal.value.ValueType
import remex.reference.CompositeReference
import remex.reference.OptionalReference
import remex.stdlib.DurationMapper
import kotlin.time.Duration

/**
 * The tasks a block scope launches, and the mutexes guarding what they share.
 */
internal interface ConcurrentScopeImpl<R : Any> : ScopeContext<R>, BlockScope<R> {

    ///////////////////////////////////////////////////////////////////////////
    // Jobs
    ///////////////////////////////////////////////////////////////////////////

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
        val [handle, result] = asyncTask(supervised, body, carried = true)
        DeferredReferenceImpl(handle, result)
    }

    // A task whose body gives a value, or returns it early. The leaves of the value go through
    // cells the task shares with this scope. Their number is only known once the body is built,
    // so the cells are declared after it, then the code jumps back to launch the task.
    // A [carried] value leaves with its task instead, which returns its leaves. A variable may
    // hold the deferred of one Async, then of another, so its Await reads the value from the task
    // that it waited for. The cells are then locals of the task alone.
    private fun <T : Any> asyncTask(
        supervised: Boolean,
        body: BlockScope<T>.() -> T,
        carried: Boolean = false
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

            bodyBlock.scoped(body).onSuccess { interceptor.intercept(bodyBlock, it) }
            returnLabel.place()

            val leaves = interceptor.result?.takeIf { carried }?.let(::leavesOf).orEmpty()

            // The values are popped with the first one on top.
            leaves.asReversed().forEach { it.operand.emit(block) }

            // A task always returns something, which tells its end from a timeout that ran out.
            if (leaves.isEmpty()) {
                Literal(true).referenceImpl.operand.emit(block)
            }

            block.addInstruction(leaves.size.returning())
        }

        scopeBlock.jump(launchedLabel)
        cellsLabel.place()

        // A body that never gives a value, like one that always throws, has no cells.
        val result = interceptor.result

        interceptor.presence?.let { cell ->
            Literal(true).referenceImpl.operand.emit(scopeBlock)
            cell.initialize(shared = !carried)
        }

        interceptor.cells.forEach { cell ->
            scopeBlock.addInstruction(NullLiteralInstruction)
            cell.initialize(shared = !carried)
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

    // A cell that the task shares with this scope, or a local that the task gets its own copy of.
    private fun LocalVariable<*>.initialize(shared: Boolean) {
        if (shared) {
            declare(scopeBlock)
        } else {
            store(scopeBlock)
        }
    }

    // The task returns the leaves of its value, see asyncTask. The deferred only tells how the
    // value is laid out. The leaves come back on the stack, the first one on top, and go once
    // into locals, so the value is used like any other one. A task that never gives a value
    // always fails, so nothing runs after its Await, like after a Kotlin call returning Nothing.
    // A value without a leaf, like Unit, is not carried, and its task returns true.
    override fun <T> DeferredReference<T>.Await(): T = notClosed {
        val shape = result
        val leaves = shape?.let(::leavesOf).orEmpty()

        operand.emit(scopeBlock)
        scopeBlock.addInstruction(leaves.size.awaiting())

        if (shape == null || leaves.isEmpty()) {
            scopeBlock.addInstruction(DropStackInstruction)
            return@notClosed shape ?: throw UnreachableBlockInterruption(scopeBlock.frame)
        }

        shape.mapLeaves { leaf ->
            val local = scopeBlock.variables.createLocal("awaited", leaf.valueType)

            local.store(scopeBlock)
            local
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Mutex
    ///////////////////////////////////////////////////////////////////////////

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

    ///////////////////////////////////////////////////////////////////////////
    // Support
    ///////////////////////////////////////////////////////////////////////////

    // A supervised task, so its failure reaches the awaiting task like in withTimeoutOrNull.
    // The task returns true, or the await gives null when the timeout runs out first.
    override fun <T : Any> WithTimeoutOrNull(
        timeout: CompositeReference<Duration, DurationMapper>,
        body: BlockScope<T>.() -> T
    ): OptionalReference<T> = notClosed {
        val [handle, result] = asyncTask(supervised = true, body)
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

///////////////////////////////////////////////////////////////////////////
// Utilities
///////////////////////////////////////////////////////////////////////////

private const val TOO_MANY_LEAVES = "Reached the maximum number of leaves of a task result"

// A task returns one value as it is, and several through the instructions that carry them, so
// the most common result costs no more than the value itself.
private fun Int.returning(): Instruction = when {
    this <= 1 -> ReturnTaskInstruction
    else -> ReturnValuesTaskInstruction(toShortChecking { TOO_MANY_LEAVES })
}

private fun Int.awaiting(): Instruction = when {
    this <= 1 -> AwaitTaskInstruction
    else -> AwaitValuesTaskInstruction(toShortChecking { TOO_MANY_LEAVES })
}
