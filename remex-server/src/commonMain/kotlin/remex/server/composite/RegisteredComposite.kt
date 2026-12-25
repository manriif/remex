package remex.server.composite

import remex.adapter.LeafReader
import remex.server.service.ValueOrder

/**
 * A composite a service declares: its text, and its order when its type is comparable.
 */
internal class RegisteredComposite(
    val text: (transfer: LeafReader) -> String,
    val order: ValueOrder<*>?
)
