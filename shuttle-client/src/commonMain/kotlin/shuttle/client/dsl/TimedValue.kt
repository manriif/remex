@file:Suppress("PropertyName")

package shuttle.client.dsl

import kotlin.time.Duration
import shuttle.client.dsl.reference.CompositeReference
import shuttle.service.DurationMapper

// The value of a measured body and the time it took, like Kotlin's TimedValue.
public data class TimedValue<T>(
    public val Value: T,
    public val Duration: CompositeReference<Duration, DurationMapper>
)
