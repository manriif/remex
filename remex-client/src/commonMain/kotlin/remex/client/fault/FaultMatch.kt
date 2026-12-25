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
package remex.client.fault

import remex.client.field.encodeLeaves
import remex.client.service.RegisteredService
import remex.client.session.ClientSession
import remex.stdlib.STDLIB_SERVICE
import remex.transport.Writer

/**
 * A concrete fault that fits a throwable, with its model.
 */
internal class FaultMatch<Model : Any>(
    val fault: CatchableImpl.Concrete<Model, *>,
    val model: Model
) {

    /**
     * The fault, then its typed leaves, as the server reads a fault it receives.
     */
    fun encode(writer: Writer, session: ClientSession) {
        writer.writeShort(fault.namespace)
        writer.writeShort(fault.identifier)
        fault.encoder.encodeLeaves(writer, model, session)
    }
}

///////////////////////////////////////////////////////////////////////////
// Matching
///////////////////////////////////////////////////////////////////////////

/**
 * The most specific fault that fits, like on the server. The faults of the services come first.
 * The stdlib faults are tried only when none of them fits, and the stdlib throwable fits any.
 */
internal fun List<RegisteredService>.match(throwable: Throwable): FaultMatch<*> {
    val [stdlib, own] = partition { it.id == STDLIB_SERVICE }

    return match(own, throwable)
        ?: match(stdlib, throwable)
        ?: error("No fault fits $throwable")
}

// A fault loses to a fitting descendant, then the first declared wins.
// The runtime class of the model refines it to the deepest declared fault it is an instance of.
private fun List<RegisteredService>.match(
    services: List<RegisteredService>,
    throwable: Throwable
): FaultMatch<*>? {
    val faults = services.flatMap { it.faults }.filterIsInstance<CatchableImpl.Concrete<*, *>>()

    val matches = faults.mapNotNull { fault ->
        val model = fault.match(throwable) ?: return@mapNotNull null
        faults.mapNotNull { it.matchOf(model) }.maxByOrNull { ancestors(it.fault).size }
    }

    return matches.firstOrNull { match ->
        matches.none { other ->
            other.fault !== match.fault && match.fault in ancestors(other.fault)
        }
    }
}

/**
 * The ancestors of a fault, nearest first. A parent is in the same service or in the stdlib one.
 */
internal fun List<RegisteredService>.ancestors(
    fault: CatchableImpl<*, *>
): List<CatchableImpl<*, *>> {
    val stdlib = single { it.id == STDLIB_SERVICE }

    return generateSequence(fault) { child ->
        val parent = child.parent ?: return@generateSequence null
        val own = this[child.namespace.toInt()].faults

        own.firstOrNull { it.model == parent }
            ?: stdlib.faults.first { it.model == parent }
    }.drop(1).toList()
}
