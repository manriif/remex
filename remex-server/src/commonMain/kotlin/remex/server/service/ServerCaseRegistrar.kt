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
 * Registers the enums and sealed hierarchies that a service crosses, with the keys and the names
 * of their cases. The handshake matches them with those of the client, so that the positions that
 * cross are translated between both numberings.
 */
@RemexGeneratedApi
public interface ServerCaseRegistrar {

    /**
     * Registers the enum or sealed hierarchy of [type], the enum or its root, which the handshake
     * matches by its [key], named [name], with the keys of its [cases] and their [names], in the
     * order of their positions.
     */
    public fun register(
        key: Long,
        type: KClass<*>,
        name: String,
        cases: List<Long>,
        names: List<String>
    )
}
