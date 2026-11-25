package shuttle.utils.concurrent

import kotlinx.coroutines.CoroutineDispatcher

public actual val DefaultDispatcher: CoroutineDispatcher
    get() = EventLoopDispatcher
