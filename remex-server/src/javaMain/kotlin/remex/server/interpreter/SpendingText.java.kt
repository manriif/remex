package remex.server.interpreter

private val CurrentInvocation = ThreadLocal<Invocation?>()

internal actual var RunningInvocation: Invocation?
    get() = CurrentInvocation.get()
    set(value) = CurrentInvocation.set(value)
