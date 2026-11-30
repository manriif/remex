package remex.server.composite

import remex.annotation.RemexGeneratedApi
import remex.server.adapter.ResourceArgumentReader

/**
 * The order of a composite of a comparable type, like Kotlin's `compareTo`. Its values are read
 * back from their transfers, then compared.
 */
@RemexGeneratedApi
public class CompositeOrder<T>(
    private val read: (transfer: ResourceArgumentReader) -> T,
    private val comparator: Comparator<in T>
) {

    /**
     * Reads the right value, then the left one, like a binary operation pops them.
     */
    internal fun compare(transfers: ResourceArgumentReader): Int {
        val right = read(transfers)
        val left = read(transfers)

        return comparator.compare(left, right)
    }

    /**
     * The rank of each value among them, equal values sharing one, a missing value none.
     */
    internal fun ranks(transfers: List<ResourceArgumentReader?>): List<Int?> {
        val values = transfers.withIndex().mapNotNull { (index, transfer) ->
            transfer?.let { IndexedValue(index, read(it)) }
        }

        val sorted = values.sortedWith { first, second ->
            comparator.compare(first.value, second.value)
        }

        val ranks = arrayOfNulls<Int>(transfers.size)
        var rank = 0

        sorted.forEachIndexed { position, value ->
            if (position > 0 && comparator.compare(sorted[position - 1].value, value.value) != 0) {
                rank++
            }

            ranks[value.index] = rank
        }

        return ranks.asList()
    }
}

/**
 * A composite a service declares: its text, and its order when its type is comparable.
 */
internal class RegisteredComposite(
    val text: (transfer: ResourceArgumentReader) -> String,
    val order: CompositeOrder<*>?
)
