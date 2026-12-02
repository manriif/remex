@file:Suppress("FunctionName")

package remex.client.dsl.reference

import remex.client.compiler.reference.ReferenceInternal
import remex.reference.BooleanReference

/**
 * The job of a task that a program launched, like Kotlin's `Job`, which `Launch` returns.
 *
 * `Join()`, `Cancel()` and `CancelAndJoin()` act on it.
 */
public abstract class JobReference internal constructor() : ReferenceInternal<JobReference> {

    /**
     * Tells whether the job is still running, like Kotlin's `isActive`.
     */
    public abstract fun IsActive(): BooleanReference

    /**
     * Tells whether the job completed, normally, by a failure or by its cancellation, like Kotlin's
     * `isCompleted`.
     */
    public abstract fun IsCompleted(): BooleanReference

    /**
     * Tells whether the job was cancelled, or failed, like Kotlin's `isCancelled`.
     */
    public abstract fun IsCancelled(): BooleanReference
}

/**
 * The job of a task that gives a value, like Kotlin's `Deferred`, which `Async` returns. `Await()`
 * reads the value.
 *
 * @param T the type of the value
 */
public abstract class DeferredReference<out T> internal constructor() : JobReference() {

    /**
     * What the task gives, read back once awaited. Null when it never gives a value, like a task
     * that always throws, which Kotlin types Nothing.
     */
    internal abstract val result: T?
}