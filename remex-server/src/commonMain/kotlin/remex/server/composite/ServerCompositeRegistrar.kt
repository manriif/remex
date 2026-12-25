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
package remex.server.composite

import remex.adapter.LeafReader
import remex.annotation.RemexGeneratedApi
import remex.server.service.ValueOrder

/**
 * Registers the composites that a service declares, by the key of their type, mapper and
 * transfer.
 *
 * A program reads the text of a composite like Kotlin's `toString`, and orders one of a
 * comparable type like Kotlin's `compareTo`, on its value read back from its transfer.
 */
@RemexGeneratedApi
public interface ServerCompositeRegistrar {

    /**
     * Registers a composite, with its [text] and its [order], or `null` when its type is not
     * comparable.
     */
    public fun register(
        key: Long,
        text: (transfer: LeafReader) -> String,
        order: ValueOrder<*>?
    )
}
