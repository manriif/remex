@file:Suppress("FunctionName")

package remex.client.dsl

import remex.annotation.Suspending
import remex.reference.CompositeReference
import remex.reference.LongReference
import remex.stdlib.DurationMapper
import kotlin.time.Duration

public interface TimeScope<Return> {

    // Measured on the server, which runs the program.
    public fun MeasureTime(
        body: @BlockDsl BlockScope<Return>.() -> Unit
    ): CompositeReference<Duration, DurationMapper>

    public fun <T> MeasureTimedValue(
        body: @BlockDsl BlockScope<Return>.() -> T
    ): TimedValue<T>

    @Suspending
    public fun Delay(timeMillis: LongReference)

    @Suspending
    public fun Delay(duration: CompositeReference<Duration, DurationMapper>)
}