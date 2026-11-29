package remex.internal.value

import kotlin.jvm.JvmInline

/**
 * A resource by its id in the session that keeps it. A session resolves only its own ids, and only
 * the session that received a resource sends it back.
 */
@JvmInline
public value class ResourceId(public val id: Long)
