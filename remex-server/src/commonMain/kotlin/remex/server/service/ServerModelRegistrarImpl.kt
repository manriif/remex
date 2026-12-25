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

import remex.utils.closeable.CloseableScope
import kotlin.reflect.KClass

internal class ServerModelRegistrarImpl(
    private val serviceId: String,
    private val models: MutableMap<Long, RegisteredModel>,
    private val scope: CloseableScope
) : ServerModelRegistrar {

    override fun register(
        key: Long,
        type: KClass<*>,
        name: String,
        fields: List<Long>,
        names: List<String>,
        order: ValueOrder<*>?
    ) = scope.notClosed({ "Registrar is closed" }) {
        val model = RegisteredModel(type, name, fields, names, order)

        require(models.put(key, model) == null) {
            "Service $serviceId declares the model $name twice"
        }
    }
}
