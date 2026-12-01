package remex.client.stream

import remex.client.field.FieldEncoder

/**
 * Both lists are indexed by position, as pulled by the server.
 */
internal class StreamLayout<T>(
    val encoders: List<FieldEncoder<T>>,
    val streams: List<Stream<T, *>>
)