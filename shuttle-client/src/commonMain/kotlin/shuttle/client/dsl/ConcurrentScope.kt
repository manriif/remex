@file:Suppress("FunctionName")

package shuttle.client.dsl

import shuttle.client.dsl.reference.DeferredReference
import shuttle.client.dsl.reference.JobReference
import shuttle.client.dsl.reference.MutexReference
import shuttle.reference.CompositeReference
import shuttle.reference.OptionalReference
import shuttle.service.DurationMapper
import kotlin.time.Duration

public interface ConcurrentScope<Return> {

    ///////////////////////////////////////////////////////////////////////////
    // Jobs
    ///////////////////////////////////////////////////////////////////////////

    public fun Launch(
        supervised: Boolean = false,
        body: @BlockDsl BlockScope<Nothing>.() -> Unit
    ): JobReference

    // The body gives its value, or returns it early with Return, like Kotlin's async.
    public fun <T : Any> Async(
        supervised: Boolean = false,
        body: @BlockDsl BlockScope<T>.() -> T
    ): DeferredReference<T>

    public fun JobReference.Join()

    public fun JobReference.Cancel()

    public fun JobReference.CancelAndJoin()

    public fun <T> DeferredReference<T>.Await(): T

    ///////////////////////////////////////////////////////////////////////////
    // Mutex
    ///////////////////////////////////////////////////////////////////////////

    public fun Mutex(): MutexReference

    public fun MutexReference.Lock()

    public fun MutexReference.Unlock()

    @IgnorableReturnValue
    public fun <T> MutexReference.WithLock(
        body: @BlockDsl BlockScope<Return>.() -> T
    ): Expression<T>

    ///////////////////////////////////////////////////////////////////////////
    // Support
    ///////////////////////////////////////////////////////////////////////////

    // Like Async, the body runs as a task and gives its result with Return.
    // When the timeout runs out first, the task is cancelled and the result is null.
    public fun <T : Any> WithTimeoutOrNull(
        timeout: CompositeReference<Duration, DurationMapper>,
        body: @BlockDsl BlockScope<T>.() -> T
    ): OptionalReference<T>
}