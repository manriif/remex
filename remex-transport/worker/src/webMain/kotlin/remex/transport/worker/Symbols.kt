package remex.transport.worker

// The kinds of values, in the first unit of each.
internal const val BOOLEAN = 0
internal const val BYTE = 1
internal const val SHORT = 2
internal const val INT = 3
internal const val LONG = 4
internal const val FLOAT = 5
internal const val DOUBLE = 6
internal const val CHAR = 7
internal const val STRING = 8
internal const val STRING_BESIDE = 9
internal const val BYTES = 10
internal const val BYTES_BESIDE = 11

// The first unit of a value: the flag, 4 bits of kind, 10 bits of number. Then 14 bits a unit.
internal const val FIRST_BITS = 10
internal const val FIRST_PAYLOAD = 0x3FF
internal const val KIND_MASK = 0xF
internal const val PAYLOAD_BITS = 14
internal const val PAYLOAD = 0x3FFF
internal const val MORE = 0x4000
internal const val BYTE_MASK = 0xFF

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
    "String",
    "ByteArray",
    "ByteArray"
)
