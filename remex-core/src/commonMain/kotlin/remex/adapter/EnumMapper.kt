package remex.adapter

import remex.annotation.RemexGeneratedApi

/**
 * Maps an enum to the position of its entry. Remex uses it for every enum that no composite maps
 * otherwise.
 *
 * The signatures of the service functions name the entries in order, so a client and a server
 * whose entries differ never talk.
 *
 * @property entries the entries of the enum, in order
 */
public class EnumMapper<E : Enum<E>> @RemexGeneratedApi constructor(
    @RemexGeneratedApi public val entries: List<E>
) : Mapper<E, Int> {

    override fun map(value: E): Int = value.ordinal

    /**
     * @throws IllegalArgumentException if no entry is at [transfer]
     */
    override fun unmap(transfer: Int): E =
        entries.getOrNull(transfer) ?: throw IllegalArgumentException("No entry at $transfer")
}
