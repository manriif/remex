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
package remex.server.interpreter

import remex.server.service.CaseTable
import remex.server.service.RegisteredModel
import kotlin.reflect.KClass

/**
 * The tables of a session for what its client declares otherwise than the server: the positions
 * of the cases of its enums and sealed hierarchies, and the fields of its models. When the client
 * declares every one of them like the server, values cross as they are, without a lookup.
 */
internal class SessionTables(
    private val cases: Map<KClass<*>, CaseTable>,
    private val models: Map<KClass<*>, KnownFields>
) {

    private val identical = cases.values.all { it.identity } && models.values.all { it.identity }

    // Every field known, for any model of the session.
    private val all = BooleanArray(models.values.maxOfOrNull { it.model.size } ?: 0) { true }

    /**
     * The position of a case of the server as the client numbers it.
     *
     * @throws remex.server.service.UnknownCaseException if the client does not know the case
     */
    fun clientCase(type: KClass<*>, position: Int): Int =
        if (identical) position else table(type).client(position)

    /**
     * The position of a case of the client as the server numbers it.
     *
     * @throws IllegalArgumentException if the server does not know the case
     */
    fun serverCase(type: KClass<*>, position: Int): Int =
        if (identical) position else table(type).server(position)

    /**
     * Which fields of the [model] the client knows, by the position of the server.
     */
    fun knownFields(model: KClass<*>): BooleanArray =
        if (identical) all else fields(model).known

    /**
     * Fails the read of a field that the client does not know, and that has no default.
     */
    fun missingField(model: KClass<*>, position: Int): Nothing {
        val registered = fields(model).model
        val field = "${registered.name}.${registered.field(position)}"

        throw IllegalArgumentException("The client does not know $field, which has no default")
    }

    private fun table(type: KClass<*>): CaseTable = cases[type]
        ?: error("No service of the session crosses the cases of ${type.simpleName}")

    private fun fields(model: KClass<*>): KnownFields = models[model]
        ?: error("No service of the session crosses the model ${model.simpleName}")
}

/**
 * The fields of a model that the client of a session knows, by the position of the server.
 */
internal class KnownFields(val model: RegisteredModel, val known: BooleanArray) {

    /**
     * Whether the client knows every field.
     */
    val identity: Boolean = known.all { it }
}
