package shuttle.server.resource

// A resource compared by identity, since a resource may define its own equality.
internal class ResourceKey(val resource: AutoCloseable) {

    override fun equals(other: Any?): Boolean =
        other is ResourceKey && other.resource === resource

    override fun hashCode(): Int = resource.hashCode()
}
