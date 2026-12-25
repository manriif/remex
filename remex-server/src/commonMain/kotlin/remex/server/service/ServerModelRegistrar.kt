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

import remex.annotation.RemexGeneratedApi
import kotlin.reflect.KClass

/**
 * Registers the models that a service crosses, with the keys and the names of their fields. The
 * handshake matches them with those of the client, so that a field the client lacks is skipped or
 * takes its default.
 *
 * A program orders a comparable model like Kotlin's `compareTo`, on its values read back from
 * their leaves.
 */
@RemexGeneratedApi
public interface ServerModelRegistrar {

    /**
     * Registers the model of [type], which the handshake matches by its [key], named [name], with
     * the keys of its [fields] and their [names], in the order of its primary constructor. Its
     * [order] is `null` when programs cannot order it.
     */
    public fun register(
        key: Long,
        type: KClass<*>,
        name: String,
        fields: List<Long>,
        names: List<String>,
        order: ValueOrder<*>?
    )
}
