package shuttle.codec

///////////////////////////////////////////////////////////////////////////
// Collections
///////////////////////////////////////////////////////////////////////////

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

///////////////////////////////////////////////////////////////////////////
// Arrays
///////////////////////////////////////////////////////////////////////////

public fun <T> Encoder.Scope.encodeArray(
    array: Array<T>,
    encodeItem: Encoder.Scope.(T) -> Unit
) {
    encodeInt(array.size)

    array.forEach { item ->
        encodeItem(item)
    }
}

public inline fun <reified T> Decoder.Scope.decodeArray(
    decodeItem: Decoder.Scope.() -> T
): Array<T> = Array(decodeInt()) {
    decodeItem()
}