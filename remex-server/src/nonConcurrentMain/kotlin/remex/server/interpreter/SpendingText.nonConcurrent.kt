package remex.server.interpreter

/**
 * The only thread runs the steps of each invocation in turn.
 */
internal actual var RunningInvocation: Invocation? = null
