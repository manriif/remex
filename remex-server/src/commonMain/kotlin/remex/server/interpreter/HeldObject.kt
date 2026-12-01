package remex.server.interpreter

/**
 * The object of a handle as a program holds it. Wrapped, an AutoCloseable object is never taken
 * for a resource, so it is never kept, exported or closed. Equal when it holds equal objects,
 * like Kotlin's ==.
 */
internal class HeldObject(val value: Any) {

    override fun equals(other: Any?): Boolean = other is HeldObject && other.value == value

    override fun hashCode(): Int = value.hashCode()
}
