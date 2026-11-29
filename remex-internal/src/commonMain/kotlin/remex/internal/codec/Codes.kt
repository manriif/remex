package remex.internal.codec

import kotlin.enums.EnumEntries

/**
 * The entries of an enum by their [code], the byte of their own that the wire carries, so that
 * their order stays free. Decoding finds one in a single step.
 *
 * @throws IllegalStateException if two entries have the same code
 */
internal inline fun <reified E : Enum<E>> EnumEntries<E>.byCode(code: (E) -> UByte): Array<E?> {
    val table = arrayOfNulls<E>(UByte.MAX_VALUE.toInt() + 1)

    forEach { entry ->
        val other = table[code(entry).toInt()]

        check(other == null) {
            "${entry.name} has the code ${code(entry)} of ${other?.name}"
        }

        table[code(entry).toInt()] = entry
    }

    return table
}
