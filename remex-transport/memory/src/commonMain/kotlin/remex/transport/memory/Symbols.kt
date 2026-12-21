package remex.transport.memory

internal const val BOOLEAN: Byte = 0
internal const val BYTE: Byte = 1
internal const val SHORT: Byte = 2
internal const val INT: Byte = 3
internal const val LONG: Byte = 4
internal const val FLOAT: Byte = 5
internal const val DOUBLE: Byte = 6
internal const val CHAR: Byte = 7
internal const val STRING: Byte = 8
internal const val BYTE_ARRAY: Byte = 9

/**
 * The names of the kinds of values, by kind, for the message of a read of the wrong one.
 */
internal val KindNames = listOf(
    "Boolean",
    "Byte",
    "Short",
    "Int",
    "Long",
    "Float",
    "Double",
    "Char",
    "String",
    "ByteArray"
)