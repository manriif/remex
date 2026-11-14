package shuttle.adapter

import kotlin.reflect.KClass

// Maps a subtype of a composite through the mapper of its hierarchy, so both cross alike. A
// transfer that is not of the subtype is refused.
public class SubtypeMapper<T : Any, X>(
    private val mapper: Mapper<in T, X>,
    private val type: KClass<T>
) : Mapper<T, X> {

    override fun map(value: T): X = mapper.map(value)

    @Suppress("UNCHECKED_CAST")
    override fun unmap(transfer: X): T {
        val value = mapper.unmap(transfer)

        require(type.isInstance(value)) {
            "$value is not a ${type.simpleName}"
        }

        return value as T
    }
}
