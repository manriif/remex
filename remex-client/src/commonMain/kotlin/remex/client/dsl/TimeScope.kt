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
     * val [notes, elapsed] = MeasureTimedValue {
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
