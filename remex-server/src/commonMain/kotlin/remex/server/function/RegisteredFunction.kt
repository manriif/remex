package remex.server.function

/**
 * A function as its service registers it, once. Each session binds it to its own instance of the
 * service. An alias is the function as an older client knows it, without its last inputs that
 * have defaults.
 */
internal class RegisteredFunction<S>(
    val receiver: String?,
    val name: String,
    val signature: Long,
    val alias: Boolean,
    val bind: (service: S) -> ServerFunction
)
