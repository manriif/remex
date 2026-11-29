package remex.adapter

import remex.annotation.RemexGeneratedApi
import kotlin.reflect.KClass

/**
 * Maps a subtype of a composite through the mapper of its hierarchy, so that both cross alike.
 *
 * @property root the mapper of the root of the hierarchy
 */
public class SubtypeMapper<T : Any, X> @RemexGeneratedApi constructor(
    @RemexGeneratedApi public val root: Mapper<in T, X>,
    private val type: KClass<T>
) : Mapper<T, X> {

    override fun map(value: T): X = root.map(value)

    /**
     * @throws IllegalArgumentException if [transfer] is not a value of the subtype
     */
    @Suppress("UNCHECKED_CAST")
    override fun unmap(transfer: X): T {
        val value = root.unmap(transfer)

        require(type.isInstance(value)) {
            "$value is not a ${type.simpleName}"
        }

        return value as T
    }
}
