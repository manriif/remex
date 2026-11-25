package shuttle.utils.concurrent

import kotlinx.coroutines.CoroutineDispatcher

/**
 * The dispatcher Shuttle runs its coroutines on, unless given another: `Dispatchers.Default`, but
 * on the web, where it waits for no timer between its turns of the event loop.
 */
public expect val DefaultDispatcher: CoroutineDispatcher
