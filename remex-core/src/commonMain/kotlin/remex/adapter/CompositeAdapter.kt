package remex.adapter

import remex.annotation.Model
import remex.annotation.RemexGeneratedApi
import remex.reference.CompositeReference

/**
 * Adapts a composite through its mapper and the adapter of its transfer: a builtin adapter or the
 * companion of a [Model].
 *
 * @param M the type of the mapper of the hierarchy of the composite. A subtype goes through a
 * [SubtypeMapper] of it.
 * @property mapper maps a value to its transfer, and back
 * @property transfer the adapter of the transfer
 */
@RemexGeneratedApi
public class CompositeAdapter<T, M : Mapper<*, *>, X, P>(
    public val mapper: Mapper<T, X>,
    public val transfer: Adapter<X, P>
) : Adapter<T, CompositeReference<T, M>> {

    override fun LeafReader.read(): T = mapper.unmap(with(transfer) { read() })

    override fun LeafWriter.write(value: T) {
        with(transfer) { write(mapper.map(value)) }
    }

    override fun Leaves.absent() {
        with(transfer) { absent() }
    }
}
