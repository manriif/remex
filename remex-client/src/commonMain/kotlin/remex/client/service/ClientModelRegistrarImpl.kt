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
import remex.utils.closeable.CloseableScope

/**
 * Each service that crosses a model has its own key for it. The server finds the order of the
 * model under any of them, so the first one stays.
 */
internal class ClientModelRegistrarImpl(
    private val models: MutableList<RegisteredModel>,
    private val ordered: MutableMap<TwinDescriptor<*>, Long>,
    private val scope: CloseableScope
) : ClientModelRegistrar {

    override fun register(
        key: Long,
        name: String,
        fields: List<Long>,
        descriptor: TwinDescriptor<*>?
    ) = scope.notClosed({ "Registrar is closed" }) {
        models += RegisteredModel(key, name, fields)

        if (descriptor != null) {
            val _ = ordered.getOrPut(descriptor) { key }
        }
    }
}
