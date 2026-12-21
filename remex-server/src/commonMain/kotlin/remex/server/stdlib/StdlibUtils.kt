package remex.server.stdlib

// The occurrences of a text that is not empty, without overlaps, like replace finds them.
internal fun CharSequence.occurrences(value: String): Int {
    var count = 0
    var index = indexOf(value)

    while (index >= 0) {
        count++
        index = indexOf(value, index + value.length)
    }

    return count
}
