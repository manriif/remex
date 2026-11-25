@file:Suppress("FunctionName")

package remex.client.dsl

import remex.annotation.Suspending
import remex.annotation.TaskBody
import remex.client.dsl.reference.DeferredReference
import remex.client.dsl.reference.JobReference
import remex.client.dsl.reference.MutexReference
import remex.reference.CompositeReference
import remex.reference.OptionalReference
import remex.stdlib.DurationMapper
import kotlin.time.Duration

public interface ConcurrentScope<Return> {

    ///////////////////////////////////////////////////////////////////////////
    // Jobs
    ///////////////////////////////////////////////////////////////////////////

    public fun Launch(
        supervised: Boolean = false,
        @TaskBody body: @BlockDsl BlockScope<Nothing>.() -> Unit
    ): JobReference

    // The body gives its value, or returns it early with Return, like Kotlin's async.
    public fun <T : Any> Async(
        supervised: Boolean = false,
        @TaskBody body: @BlockDsl BlockScope<T>.() -> T
    ): DeferredReference<T>

    @Suspending
    public fun JobReference.Join()

    public fun JobReference.Cancel()

    @Suspending
    public fun JobReference.CancelAndJoin()

    @Suspending
    public fun <T> DeferredReference<T>.Await(): T

    ///////////////////////////////////////////////////////////////////////////
    // Mutex
    ///////////////////////////////////////////////////////////////////////////

    public fun Mutex(): MutexReference

    @Suspending
    public fun MutexReference.Lock()

    public fun MutexReference.Unlock()

    @IgnorableReturnValue
    @Suspending
    public fun <T> MutexReference.WithLock(
        body: @BlockDsl BlockScope<Return>.() -> T
    ): Expression<T>

    ///////////////////////////////////////////////////////////////////////////
    // Support
    ///////////////////////////////////////////////////////////////////////////

    // Like Async, the body runs as a task and gives its result with Return.
    // When the timeout runs out first, the task is cancelled and the result is null.
    @Suspending
    public fun <T : Any> WithTimeoutOrNull(
        timeout: CompositeReference<Duration, DurationMapper>,
        @TaskBody body: @BlockDsl BlockScope<T>.() -> T
    ): OptionalReference<T>
}