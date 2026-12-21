package remex.client.stream

import remex.adapter.Adapter
import remex.client.field.FieldLayout

/**
 * How the elements of a flow of an input are laid out: their leaves, then the flows that they
 * hold. The adapter of its elements finds their layout again in a flow nesting itself.
 */
internal class Stream(val adapter: Adapter<*, *>, layout: () -> StreamLayout) {

    private val layout by lazy(layout)

    val leaves: List<FieldLayout>
        get() = layout.leaves

    val streams: List<Stream>
        get() = layout.streams
}
