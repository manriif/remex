package shuttle.internal.value

// A resource by the session that keeps it and its id there.
// The session tells a resource of another connection apart.
public data class ResourceId(val session: Long, val id: Long)
