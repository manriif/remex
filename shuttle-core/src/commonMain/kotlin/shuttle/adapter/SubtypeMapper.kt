package shuttle.adapter

import kotlin.reflect.KClass

// Maps a subtype of a composite through the mapper of its hierarchy, its root, so both cross
// alike. A transfer that is not of the subtype is refused.
public class SubtypeMapper<T : Any, X>(
    public val root: Mapper<in T, X>,
    private val type: KClass<T>
) : Mapper<T, X> {

    override fun map(value: T): X = root.map(value)

    @Suppress("UNCHECKED_CAST")
    override fun unmap(transfer: X): T {
        val value = root.unmap(transfer)

        require(type.isInstance(value)) {
            "$value is not a ${type.simpleName}"
        }

        return value as T
    }
}
