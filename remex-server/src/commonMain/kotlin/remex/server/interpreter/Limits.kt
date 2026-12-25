/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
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
