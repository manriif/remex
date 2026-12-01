package remex.server.interpreter

import kotlin.native.concurrent.ThreadLocal

@ThreadLocal
internal actual var RunningInvocation: Invocation? = null
