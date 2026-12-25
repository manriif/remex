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
package remex.client.service

import remex.adapter.TwinDescriptor
import remex.annotation.RemexGeneratedApi

/**
 * Registers the models that a service crosses, with the keys of their fields. The handshake sends
 * them, so the server skips the fields that the client lacks, or fills them with their defaults.
 * The generated stub of the service calls it.
 */
@RemexGeneratedApi
public interface ClientModelRegistrar {

    /**
     * Registers the model of [key], named [name], with the keys of its [fields] in the order of its
     * primary constructor. A model that programs can order gives the [descriptor] of its twin,
     * `null` otherwise.
     */
    public fun register(
        key: Long,
        name: String,
        fields: List<Long>,
        descriptor: TwinDescriptor<*>?
    )
}
