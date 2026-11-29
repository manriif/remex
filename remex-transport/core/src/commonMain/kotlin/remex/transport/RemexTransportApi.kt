package remex.transport

/**
 * Marks an API reserved for the transports and the Remex client and server. An application hands
 * a transport to its client or server, and never reaches its connections itself.
 */
@RequiresOptIn(
    message = "This API is reserved for the transports and the Remex client and server.",
    level = ERROR
)
@Retention(BINARY)
@Target(FUNCTION, PROPERTY)
public annotation class RemexTransportApi
