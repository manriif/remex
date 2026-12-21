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
 * It is passed with its exact type, unlike Kotlin's `Deferred`: a
 * `DeferredReference<IntReference>` does not stand for a
 * `DeferredReference<OptionalReference<IntReference>>`. Its task returns the value as its own type
 * lays it out, and a nullable model has a presence that a model lacks. Give the `Async` the type
 * of the place instead, as in `Async<OptionalReference<IntReference>> { count }`.
 *
 * @param T the type of the value
 */
public abstract class DeferredReference<T> internal constructor() : JobReference() {

    /**
     * How the value that the task gives is laid out. `Await` reads the value itself from the task
     * that it waited for. Null when the task never gives a value, like one that always throws,
     * which Kotlin types Nothing.
     */
    internal abstract val result: T?
}