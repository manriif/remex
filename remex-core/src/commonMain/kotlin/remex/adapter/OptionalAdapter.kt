package remex.adapter

import remex.annotation.RemexGeneratedApi
import remex.reference.OptionalReference

/**
 * Adapts a nullable value, from the adapter of what it holds. A value that takes the null in its
 * own leaf, like a builtin, crosses as that leaf, any other behind its presence.
 *
 * @property adapter the adapter of the value when it is present
 */
@RemexGeneratedApi
public class OptionalAdapter<T, I>(public val adapter: Adapter<T, I>) :
    Adapter<T?, OptionalReference<I>> {

    override fun LeafReader.read(): T? = with(adapter) { readNullable() }

    override fun LeafWriter.write(value: T?) {
        with(adapter) { writeNullable(value) }
    }

    // The nullable form of a nullable value is itself.
    override fun LeafReader.readNullable(): T? = read()

    override fun LeafWriter.writeNullable(value: T?) {
        write(value)
    }

    override fun Leaves.absent() {
        with(adapter) { absentNullable() }
    }

    override fun Leaves.absentNullable() {
        absent()
    }

    override fun equals(other: Any?): Boolean =
        other is OptionalAdapter<*, *> && other.adapter == adapter

    override fun hashCode(): Int = 31 * adapter.hashCode() + 8
}
