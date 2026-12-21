package remex.adapter

import remex.annotation.Model

/**
 * Converts the values of a composite to a type that Remex transfers, a builtin or a [Model] of
 * plain data, and back. A service lists the mapper of each of its composites, in an object:
 *
 * ```kotlin
 * object ColorMapper : Mapper<Color, Int> {
 *
 *     override fun map(value: Color): Int = value.rgb
 *
 *     override fun unmap(transfer: Int): Color = Color(transfer)
 * }
 * ```
 *
 * Both sides use the mapper, so a composite crosses the wire as its transfer.
 *
 * @param T the type of the composite
 * @param Transfer the type that crosses the wire
 */
public interface Mapper<T, Transfer> {

    /**
     * Converts [value] to its transfer.
     */
    public fun map(value: T): Transfer

    /**
     * Converts [transfer] back to a value of the composite.
     */
    public fun unmap(transfer: Transfer): T
}
