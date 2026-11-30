package remex.server.resource

import kotlin.concurrent.Volatile

/**
 * A resource compared by identity, since a resource may define its own equality.
 */
internal class ResourceKey(val resource: AutoCloseable) {

    /**
     * Set once the session no longer keeps the resource, so a handle resolved before fails.
     */
    @Volatile
    var released: Boolean = false

    override fun equals(other: Any?): Boolean =
        other is ResourceKey && other.resource === resource

    override fun hashCode(): Int = resource.hashCode()
}
