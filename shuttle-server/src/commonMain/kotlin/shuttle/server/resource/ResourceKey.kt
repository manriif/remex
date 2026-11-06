package shuttle.server.resource

// A resource compared by identity, since a resource may define its own equality.
internal class ResourceKey(val resource: AutoCloseable) {

    override fun equals(other: Any?): Boolean =
        other is ResourceKey && other.resource === resource

    override fun hashCode(): Int = resource.hashCode()
}

// Shuttle closes resources nobody waits on, so a failure to close has no one to reach.
internal fun AutoCloseable.closeQuietly() {
    val _ = runCatching { close() }
}
