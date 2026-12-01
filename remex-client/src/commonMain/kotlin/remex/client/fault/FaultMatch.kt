package remex.client.fault

import remex.client.service.RegisteredService
import remex.client.session.ClientSession
import remex.internal.codec.encodeCollection
import remex.internal.session.encodeLeaf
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
        writer.encodeCollection(fault.encoders) { encodeLeaf(it.leaf(model, session)) }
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
    val (stdlib, own) = partition { it.id == STDLIB_SERVICE }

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
