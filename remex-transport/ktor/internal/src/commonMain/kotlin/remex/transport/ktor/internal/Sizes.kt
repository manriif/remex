package remex.transport.ktor.internal

internal const val INITIAL_CAPACITY = 128
internal const val MAX_VAR_INT_BYTES = 5

// A number in LEB128 takes groups of seven bits, each with a flag telling that another follows.
internal const val GROUP_BITS = 7
internal const val GROUP_MASK = 0x7F
internal const val MORE = 0x80

internal const val TRUE: Byte = 1
internal const val FALSE: Byte = 0

/**
 * Returns how many bytes a number takes in unsigned LEB128.
 */
internal fun varLongSize(value: Long): Int =
    maxOf(1, (Long.SIZE_BITS + 6 - value.countLeadingZeroBits()) / 7)