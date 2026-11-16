package shuttle.server.interpreter

private val CurrentBlockingTask = ThreadLocal<Task?>()

internal actual var BlockingTask: Task?
    get() = CurrentBlockingTask.get()
    set(value) = CurrentBlockingTask.set(value)
