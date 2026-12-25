package remex.server.composite

import remex.adapter.LeafReader
import remex.annotation.RemexGeneratedApi
import remex.server.service.ValueOrder

/**
 * Registers the composites that a service declares, by the key of their type, mapper and
 * transfer.
 *
 * A program reads the text of a composite like Kotlin's `toString`, and orders one of a
 * comparable type like Kotlin's `compareTo`, on its value read back from its transfer.
 */
@RemexGeneratedApi
public interface ServerCompositeRegistrar {

    /**
     * Registers a composite, with its [text] and its [order], or `null` when its type is not
     * comparable.
     */
    public fun register(
        key: Long,
        text: (transfer: LeafReader) -> String,
        order: ValueOrder<*>?
    )
}
