package shuttle.utils.concurrent

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

public actual val DefaultDispatcher: CoroutineDispatcher
    get() = Dispatchers.Default
