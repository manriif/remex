package remex.client.stream

import remex.client.field.FieldLayout

/**
 * Both lists are indexed by position, as pulled by the server.
 */
internal class StreamLayout(
    val leaves: List<FieldLayout>,
    val streams: List<Stream>
)
