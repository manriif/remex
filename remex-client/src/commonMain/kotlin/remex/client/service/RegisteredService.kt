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

import remex.client.fault.CatchableImpl

internal data class RegisteredService(
    val id: String,
    val functions: List<RegisteredFunction>,
    val faults: List<CatchableImpl<*, *>>,
    val cases: List<RegisteredCases>,
    val models: List<RegisteredModel>,
    val composites: List<RegisteredComposite>
)

/**
 * An enum or a sealed hierarchy as the handshake sends it: the key of its hierarchy, then the keys
 * of its cases in the order of their positions.
 */
internal class RegisteredCases(val key: Long, val cases: List<Long>)

/**
 * A model as the handshake sends it: its key, then the keys of its fields in the order of its
 * primary constructor. The name tells it in a refusal.
 */
internal class RegisteredModel(val key: Long, val name: String, val fields: List<Long>)

/**
 * A composite as the handshake sends it: the key of its type, mapper and transfer. The name tells
 * it in a refusal.
 */
internal class RegisteredComposite(val key: Long, val name: String)
