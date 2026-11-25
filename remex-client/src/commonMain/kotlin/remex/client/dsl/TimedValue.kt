@file:Suppress("PropertyName")

package remex.client.dsl

import kotlin.time.Duration
import remex.stdlib.DurationMapper
import remex.reference.CompositeReference

// The value of a measured body and the time it took, like Kotlin's TimedValue.
public data class TimedValue<T>(
    public val Value: T,
    public val Duration: CompositeReference<Duration, DurationMapper>
)
