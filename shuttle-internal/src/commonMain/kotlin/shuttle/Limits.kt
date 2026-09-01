package shuttle

import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.fetchAndIncrement
import kotlin.reflect.KMutableProperty0

/**
 * Exception thrown when a limit has been reached.
 */
public class LimitReachedException(message: String) : RuntimeException(message)

///////////////////////////////////////////////////////////////////////////
// Byte
///////////////////////////////////////////////////////////////////////////

public fun Int.toByteChecking(
    maxValue: Byte = Byte.MAX_VALUE,
    lazyMessage: () -> String = {
        "Integer value exceed the maximum allowed Byte value ($this > $maxValue)"
    }
): Byte {
    if (this >= maxValue.toInt()) {
        throw LimitReachedException(lazyMessage())
    }

    return toByte()
}

/**
 * Returns the actual value held by this [AtomicInt] and increments it, throwing a
 * [LimitReachedException] if the maximum allowed value have been reached.
 */
@IgnorableReturnValue
public fun AtomicInt.getAndIncrementChecking(
    maxValue: Byte,
    lazyMessage: () -> String
): Byte {
    val value = fetchAndIncrement()

    if (value >= maxValue.toInt()) {
        throw LimitReachedException(lazyMessage())
    }

    return value.toByte()
}

/**
 * Returns the actual value held by [property] and increments it, throwing a [LimitReachedException]
 * if the maximum allowed value have been reached.
 */
@IgnorableReturnValue
public fun getAndIncrementChecking(
    property: KMutableProperty0<Byte>,
    lazyMessage: () -> String
): Byte {
    val value = property.get()

    if (value >= Byte.MAX_VALUE) {
        throw LimitReachedException(lazyMessage())
    }

    property.set((value + 1).toByte())
    return value
}

///////////////////////////////////////////////////////////////////////////
// Short
///////////////////////////////////////////////////////////////////////////

public fun Int.toShortChecking(
    maxValue: Short = Short.MAX_VALUE,
    lazyMessage: () -> String = {
        "Integer value exceed the maximum allowed Short value ($this > $maxValue)"
    }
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
@IgnorableReturnValue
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
@IgnorableReturnValue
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