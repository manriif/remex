@file:Suppress("FunctionName")

package shuttle.client.dsl

import shuttle.reference.CompositeReference
import shuttle.reference.LongReference
import shuttle.service.DurationMapper
import kotlin.time.Duration

public interface TimeScope<Return> {

    // Measured on the server, which runs the program.
    public fun MeasureTime(
        body: @BlockDsl BlockScope<Return>.() -> Unit
    ): CompositeReference<Duration, DurationMapper>

    public fun <T> MeasureTimedValue(
        body: @BlockDsl BlockScope<Return>.() -> T
    ): TimedValue<T>

    public fun Delay(timeMillis: LongReference)

    public fun Delay(duration: CompositeReference<Duration, DurationMapper>)
}