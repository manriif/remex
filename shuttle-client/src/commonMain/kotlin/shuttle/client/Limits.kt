package shuttle.client

internal inline fun Int.toShortChecking(
    lazyMessage: () -> String = { "Reached the maximum of ${Short.MAX_VALUE}" }
): Short {
    check(this < Short.MAX_VALUE, lazyMessage)
    return toShort()
}
