package remex.server.resource

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import remex.server.SuspendCloseable

/**
 * Whether the object is a resource: one that closes, in place or by suspending.
 */
internal fun Any.isResource(): Boolean = this is AutoCloseable || this is SuspendCloseable

/**
 * The plugin refuses to bind another class to a resource marker. So only an adapter written by
 * hand fails here, where its object enters Remex and not when it is closed.
 */
internal fun checkResource(value: Any) = require(value.isResource()) {
    "${value::class.simpleName} is not a resource, it is neither AutoCloseable nor SuspendCloseable"
}

/**
 * Closes a resource the way its class closes. A suspending close is never cancelled: the
 * invocation or the session that held the resource may be, and nothing closes a resource again
 * after a close that gave up.
 */
internal suspend fun closeResource(resource: Any) {
    when (resource) {
        is SuspendCloseable -> withContext(NonCancellable) { resource.close() }
        is AutoCloseable -> resource.close()
        else -> error("${resource::class.simpleName} is not a resource")
    }
}
