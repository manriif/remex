package shuttle.server.interpreter

import shuttle.LimitExceededException
import shuttle.server.ServerLimits

// A collection a program builds, or a byte array.
internal fun ServerLimits.checkSize(size: Int) = checkSize(size.toLong())

internal fun ServerLimits.checkSize(size: Long) {
    if (size > collectionSize) {
        throw LimitExceededException(ServerLimits::collectionSize.name)
    }
}

// A string a program builds, checked before it exists when its length is known ahead.
internal fun ServerLimits.checkLength(length: Long) {
    if (length > stringLength) {
        throw LimitExceededException(ServerLimits::stringLength.name)
    }
}

// How many elements a flow runs ahead of its collection.
internal fun ServerLimits.checkBuffer(capacity: Int) {
    if (capacity > flowBuffer) {
        throw LimitExceededException(ServerLimits::flowBuffer.name)
    }
}
