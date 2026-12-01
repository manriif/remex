package remex.server.interpreter

import remex.LimitExceededException
import remex.server.ServerLimits

/**
 * Checks the size of a collection that a program builds, or of a byte array.
 */
internal fun ServerLimits.checkSize(size: Int) = checkSize(size.toLong())

internal fun ServerLimits.checkSize(size: Long) {
    if (size > collectionSize) {
        throw LimitExceededException(ServerLimits::collectionSize.name)
    }
}

/**
 * Checks the length of a string that a program builds, before it exists when its length is known
 * ahead.
 */
internal fun ServerLimits.checkLength(length: Long) {
    if (length > stringLength) {
        throw LimitExceededException(ServerLimits::stringLength.name)
    }
}

/**
 * Checks how many elements a flow runs ahead of its collection.
 */
internal fun ServerLimits.checkBuffer(capacity: Int) {
    if (capacity > flowBuffer) {
        throw LimitExceededException(ServerLimits::flowBuffer.name)
    }
}
