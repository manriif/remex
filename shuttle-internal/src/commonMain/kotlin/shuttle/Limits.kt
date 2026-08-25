package shuttle

import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.fetchAndIncrement
import kotlin.reflect.KMutableProperty0

/**
 * Exception thrown when a limit has been reached.
 */
public class LimitReachedException(message: String) : RuntimeException(message)

///////////////////////////////////////////////////////////////////////////
// Short
///////////////////////////////////////////////////////////////////////////

public fun Int.toShortChecking(
    maxValue: Short = Short.MAX_VALUE,
    lazyMessage: () -> String = { "Unexpected short value: $this" }
): Short {
    if (this >= maxValue.toInt()) {
        throw LimitReachedException(lazyMessage())
    }

    return toShort()
}

/**
 * Returns the actual value held by this [AtomicInt] and increments it, throwing a
 * [LimitReachedException] if the maximum allowed value have been reached.
 */
public fun AtomicInt.getAndIncrementChecking(
    maxValue: Short,
    lazyMessage: () -> String
): Short {
    val value = fetchAndIncrement()

    if (value >= maxValue.toInt()) {
        throw LimitReachedException(lazyMessage())
    }

    return value.toShort()
}

/**
 * Returns the actual value held by [property] and increments it, throwing a [LimitReachedException]
 * if the maximum allowed value have been reached.
 */
public fun getAndIncrementChecking(
    property: KMutableProperty0<Short>,
    lazyMessage: () -> String
): Short {
    val value = property.get()

    if (value >= Short.MAX_VALUE) {
        throw LimitReachedException(lazyMessage())
    }

    property.set((value + 1).toShort())
    return value
}