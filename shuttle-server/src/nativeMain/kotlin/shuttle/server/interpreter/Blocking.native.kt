package shuttle.server.interpreter

import kotlin.native.concurrent.ThreadLocal

@ThreadLocal
internal actual var BlockingTask: Task? = null
