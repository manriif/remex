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
package remex.adapter

import remex.annotation.RemexGeneratedApi

/**
 * Maps an enum to the position of its entry. Remex uses it for every enum that no composite maps
 * otherwise.
 *
 * A client and a server match the entries by their names, so each side numbers them in its own
 * order, and a server adds entries without breaking its older clients.
 *
 * @property entries the entries of the enum, in order
 */
public class EnumMapper<E : Enum<E>> @RemexGeneratedApi constructor(
    @RemexGeneratedApi public val entries: List<E>
) : Mapper<E, Int> {

    override fun map(value: E): Int = value.ordinal

    /**
     * @throws IllegalArgumentException if no entry is at [transfer]
     */
    override fun unmap(transfer: Int): E =
        entries.getOrNull(transfer) ?: throw IllegalArgumentException("No entry at $transfer")
}
