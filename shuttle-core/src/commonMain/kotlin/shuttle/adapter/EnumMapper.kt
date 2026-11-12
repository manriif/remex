package shuttle.adapter

// Maps an enum to the position of its entry, unless a composite maps it otherwise. Function
// signatures name the entries in order, so a client and a server whose entries differ never talk.
public class EnumMapper<E : Enum<E>>(public val entries: List<E>) : Mapper<E, Int> {

    override fun map(value: E): Int = value.ordinal

    override fun unmap(transfer: Int): E =
        entries.getOrNull(transfer) ?: throw IllegalArgumentException("No entry at $transfer")
}
