package remex.adapter

import remex.annotation.RemexGeneratedApi

/**
 * Maps an object of a sealed hierarchy whose cases are all objects to its position, like an enum
 * entry. Remex uses it unless a composite maps the hierarchy otherwise.
 *
 * The objects are listed depth-first: the companion of a sealed class first, then its other cases
 * by name, so the objects below a class follow each other. An object stands for itself, and a
 * companion for its whole class.
 *
 * @property objects the objects of the hierarchy, in the order of their positions
 * @property sizes how many positions each object covers from its own
 */
public class SealedObjectMapper<T : Any> @RemexGeneratedApi constructor(
    @RemexGeneratedApi public val objects: List<T>,
    @RemexGeneratedApi public val sizes: List<Int>
) : Mapper<T, Int> {

    /**
     * @throws IllegalArgumentException if [value] is not an object of the hierarchy
     */
    override fun map(value: T): Int {
        val position = objects.indexOfFirst { it === value }
        require(position >= 0) { "$value is not an object of the hierarchy" }

        return position
    }

    /**
     * @throws IllegalArgumentException if no object is at [transfer]
     */
    override fun unmap(transfer: Int): T =
        objects.getOrNull(transfer) ?: throw IllegalArgumentException("No object at $transfer")

    /**
     * Returns the positions that [value] stands for: its own, or those of every object of the
     * class of a companion.
     *
     * @throws IllegalArgumentException if [value] is not an object of the hierarchy
     */
    @RemexGeneratedApi
    public fun positions(value: T): IntRange {
        val position = map(value)
        return position until position + sizes[position]
    }
}
