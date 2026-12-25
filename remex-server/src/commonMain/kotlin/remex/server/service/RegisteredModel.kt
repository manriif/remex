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
package remex.server.service

import kotlin.reflect.KClass

/**
 * The fields of a model that a service crosses, in the order of its primary constructor, with the
 * keys that the handshake matches them by: a field by its name and its type. The generated code
 * of the model names it by its [type]. It has an [order] when programs can order it.
 */
internal class RegisteredModel(
    val type: KClass<*>,
    val name: String,
    private val keys: List<Long>,
    private val names: List<String>,
    val order: ValueOrder<*>?
) {

    /**
     * The number of fields of the model.
     */
    val size: Int
        get() = keys.size

    /**
     * Which fields a client that lists the [client] keys knows, by the position of the server.
     * Null when the client lists a field that the server lacks, or its fields in another order,
     * so that their leaves cannot line up.
     */
    fun known(client: List<Long>): BooleanArray? {
        val known = BooleanArray(keys.size)
        var position = 0

        for (key in client) {
            while (position < keys.size && keys[position] != key) {
                position++
            }

            if (position == keys.size) {
                return null
            }

            known[position++] = true
        }

        return known
    }

    /**
     * The name of the field at a position of the server.
     */
    fun field(position: Int): String = names[position]
}
