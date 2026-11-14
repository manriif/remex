package shuttle.server.interpreter

private val CurrentBlockingInvocation = ThreadLocal<Invocation?>()

internal actual var BlockingInvocation: Invocation?
    get() = CurrentBlockingInvocation.get()
    set(value) = CurrentBlockingInvocation.set(value)
