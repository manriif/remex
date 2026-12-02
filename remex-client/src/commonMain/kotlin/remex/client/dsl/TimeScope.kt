@file:Suppress("FunctionName")

package remex.client.dsl

import remex.annotation.Suspending
import remex.reference.CompositeReference
import remex.reference.LongReference
import remex.stdlib.DurationMapper
import kotlin.time.Duration

/**
 * The delays and the time measures of a program, which run on the server.
 *
 * @param Return the type that `Return` gives back inside the measured bodies
 */
public interface TimeScope<Return> {

    /**
     * Runs [body] and gives the time that it took on the server, like Kotlin's `measureTime`.
     *
     * ```kotlin
     * val elapsed by MeasureTime {
     *     Sync()
     * }
     * ```
     */
    public fun MeasureTime(
        body: @BlockDsl BlockScope<Return>.() -> Unit
    ): CompositeReference<Duration, DurationMapper>

    /**
     * Runs [body] and gives its value with the time that it took on the server, like Kotlin's
     * `measureTimedValue`.
     *
     * ```kotlin
     * val (notes, elapsed) = MeasureTimedValue {
     *     Search(query)
     * }
     * ```
     */
    public fun <T> MeasureTimedValue(body: @BlockDsl BlockScope<Return>.() -> T): TimedValue<T>

    /**
     * Suspends the current task for [timeMillis] milliseconds, like Kotlin's `delay`. The other
     * tasks of the program go on meanwhile.
     */
    @Suspending
    public fun Delay(timeMillis: LongReference)

    /**
     * Suspends the current task for [duration], like Kotlin's `delay`. The other tasks of the
     * program go on meanwhile.
     */
    @Suspending
    public fun Delay(duration: CompositeReference<Duration, DurationMapper>)
}
