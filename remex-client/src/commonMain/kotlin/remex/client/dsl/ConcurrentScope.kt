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

/**
 * The tasks of a program: launching them, waiting for them, and guarding their shared state with
 * a mutex.
 *
 * The tasks of a program run on one thread of the server, like coroutines on one thread, so they
 * never run in parallel. The program ends once all its tasks end, like a `coroutineScope`.
 *
 * @param Return the type that `Return` gives back inside [WithLock]
 */
public interface ConcurrentScope<Return> {

    ///////////////////////////////////////////////////////////////////////////
    // Jobs
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Runs [body] as a new task, like Kotlin's `launch`, and returns its job.
     *
     * A failing task cancels the whole program, unless it is [supervised], when its failure ends
     * that task alone.
     *
     * ```kotlin
     * val pricing by Launch {
     *     For(order.Lines) { _, line ->
     *         total += line.Price * line.Quantity
     *     }
     * }
     *
     * pricing.Join()
     * ```
     *
     * The body cannot use the `Break` or `Continue` of an enclosing loop, nor the element of an
     * enclosing `For` over a flow. The compiler plugin reports them as `LOOP_CONTROL_IN_TASK` and
     * `FLOW_ELEMENT_IN_TASK`.
     */
    public fun Launch(
        supervised: Boolean = false,
        @TaskBody body: @BlockDsl BlockScope<Nothing>.() -> Unit
    ): JobReference

    /**
     * Runs [body] as a new task that gives a value, like Kotlin's `async`, and returns the value to
     * come.
     *
     * The body gives its value as its last expression, or returns it early with `Return`. A failing
     * task cancels the whole program, unless it is [supervised], when its failure reaches only the
     * tasks that await it.
     *
     * ```kotlin
     * val customer by Async { order.Customer.Trim() }
     * val name by customer.Await()
     * ```
     */
    public fun <T : Any> Async(
        supervised: Boolean = false,
        @TaskBody body: @BlockDsl BlockScope<T>.() -> T
    ): DeferredReference<T>

    /**
     * Suspends the current task until the job completes, like Kotlin's `join`.
     */
    @Suspending
    public fun JobReference.Join()

    /**
     * Cancels the job, like Kotlin's `cancel`, without waiting for it to complete.
     */
    public fun JobReference.Cancel()

    /**
     * Cancels the job and suspends until it completes, like Kotlin's `cancelAndJoin`.
     */
    @Suspending
    public fun JobReference.CancelAndJoin()

    /**
     * Suspends until the task gives its value, and returns it, like Kotlin's `await`. A task that
     * failed throws its failure here.
     */
    @Suspending
    public fun <T> DeferredReference<T>.Await(): T

    ///////////////////////////////////////////////////////////////////////////
    // Mutex
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Creates a mutex that the tasks of the program share, like `Mutex()` of kotlinx.coroutines.
     *
     * Tasks never run in parallel, but a task can suspend in the middle of a change, like at a call
     * of a service function. A mutex keeps the other tasks out until the change is complete.
     */
    public fun Mutex(): MutexReference

    /**
     * Locks the mutex, like Kotlin's `lock`, and suspends while another task holds it.
     */
    @Suspending
    public fun MutexReference.Lock()

    /**
     * Unlocks the mutex, like Kotlin's `unlock`.
     */
    public fun MutexReference.Unlock()

    /**
     * Runs [body] while holding the mutex, like Kotlin's `withLock`, and unlocks it after the body,
     * whether it completes or fails.
     *
     * The whole gives the value of the body, which a `val` holds with `by`.
     *
     * ```kotlin
     * mutex.WithLock {
     *     total += line.Price * line.Quantity
     * }
     * ```
     */
    @IgnorableReturnValue
    @Suspending
    public fun <T> MutexReference.WithLock(
        body: @BlockDsl BlockScope<Return>.() -> T
    ): Expression<T>

    ///////////////////////////////////////////////////////////////////////////
    // Support
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Runs [body] as a task limited to [timeout], like Kotlin's `withTimeoutOrNull`, and gives its
     * value, or null when the time runs out first.
     *
     * The body gives its value as its last expression, or returns it early with `Return`. A body
     * still running when the time runs out is cancelled.
     *
     * ```kotlin
     * val count by WithTimeoutOrNull(Literal(5.seconds)) {
     *     Search(query).Size
     * } OrElse Literal(0)
     * ```
     */
    @Suspending
    public fun <T : Any> WithTimeoutOrNull(
        timeout: CompositeReference<Duration, DurationMapper>,
        @TaskBody body: @BlockDsl BlockScope<T>.() -> T
    ): OptionalReference<T>
}
