package remex.client.dsl.reference

import remex.client.compiler.reference.ReferenceInternal

/**
 * A mutex that the tasks of a program share, like the `Mutex` of kotlinx.coroutines. `Mutex()`
 * creates it, and `WithLock`, `Lock()` and `Unlock()` use it.
 */
public abstract class MutexReference internal constructor() : ReferenceInternal<MutexReference>
