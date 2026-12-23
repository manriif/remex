@file:Suppress("PropertyName")

package remex.client.dsl

import remex.reference.CompositeReference
import remex.stdlib.DurationMapper
import kotlin.time.Duration

/**
 * The value that a measured body gave and the time that it took, like Kotlin's `TimedValue`.
 *
 * `MeasureTimedValue` returns it, and it splits like a Kotlin data class, as in
 * `val [notes, elapsed] = MeasureTimedValue { ... }`.
 */
public data class TimedValue<T>(

    /**
     * The value that the body gave, stored when the body ended.
     */
    public val Value: T,

    /**
     * The time that the body took on the server.
     */
    public val Duration: CompositeReference<Duration, DurationMapper>
)
