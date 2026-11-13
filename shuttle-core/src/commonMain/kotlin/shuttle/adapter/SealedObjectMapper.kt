package shuttle.adapter

// Maps an object of a sealed hierarchy whose cases are all objects to its position, like an enum
// entry, unless a composite maps the hierarchy otherwise. The objects are listed depth-first,
// the companion of a sealed class first, then its other cases by name, so the objects below a
// class follow each other. An object stands for itself, a companion for its whole class: sizes
// gives how many positions each one covers from its own.
public class SealedObjectMapper<T : Any>(
    public val objects: List<T>,
    public val sizes: List<Int>
) : Mapper<T, Int> {

    override fun map(value: T): Int {
        val position = objects.indexOfFirst { it === value }
        require(position >= 0) { "$value is not an object of the hierarchy" }

        return position
    }

    override fun unmap(transfer: Int): T =
        objects.getOrNull(transfer) ?: throw IllegalArgumentException("No object at $transfer")

    // The positions an object stands for: itself, or every object of the class of a companion.
    public fun positions(value: T): IntRange {
        val position = map(value)
        return position until position + sizes[position]
    }
}
