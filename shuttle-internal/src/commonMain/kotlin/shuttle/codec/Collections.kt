package shuttle.codec

public fun <T> Encoder.Scope.encodeCollection(
    collection: Collection<T>,
    encodeItem: Encoder.Scope.(T) -> Unit
) {
    encodeInt(collection.size)

    collection.forEach { item ->
        encodeItem(item)
    }
}

public fun <T> Decoder.Scope.decodeList(
    decodeItem: Decoder.Scope.() -> T
): List<T> = List(decodeInt()) {
    decodeItem()
}