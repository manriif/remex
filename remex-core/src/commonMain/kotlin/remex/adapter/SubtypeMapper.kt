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
import kotlin.reflect.KClass

/**
 * Maps a subtype of a composite through the mapper of its hierarchy, so that both cross alike.
 *
 * @property root the mapper of the root of the hierarchy
 */
public class SubtypeMapper<T : Any, X> @RemexGeneratedApi constructor(
    @RemexGeneratedApi public val root: Mapper<in T, X>,
    private val type: KClass<T>
) : Mapper<T, X> {

    override fun map(value: T): X = root.map(value)

    /**
     * @throws IllegalArgumentException if [transfer] is not a value of the subtype
     */
    @Suppress("UNCHECKED_CAST")
    override fun unmap(transfer: X): T {
        val value = root.unmap(transfer)

        require(type.isInstance(value)) {
            "$value is not a ${type.simpleName}"
        }

        return value as T
    }
}
