package remex.client.compiler.reference

import remex.adapter.Twin
import remex.client.compiler.block.Block
import remex.internal.instruction.OrderedComparisonOperationInstruction
import remex.internal.instruction.RankOrderedListInstruction
import remex.reference.IntReference

// The order of a comparable model is the one of its Kotlin class. The server gives it: it reads
// the values back from the leaves of their twins, through a service that crosses the model.

/**
 * The order of two twins of a comparable model, like Kotlin's compareTo.
 */
internal fun Twin<*>.compareTo(other: Twin<*>): IntReference {
    val descriptor = descriptor()

    return BuiltinType.Int { block ->
        leavesOf(this).asReversed().forEach { it.operand.emit(block) }
        leavesOf(other).asReversed().forEach { it.operand.emit(block) }
        block.addInstruction { OrderedComparisonOperationInstruction(descriptor.modelKey) }
    }
}

/**
 * Ranks the list of keys of this model on the stack, so that the server orders them by their
 * first leaf.
 */
internal fun Twin<*>.rank(block: Block<*>, optional: Boolean) {
    val descriptor = descriptor()
    block.addInstruction { RankOrderedListInstruction(descriptor.modelKey, optional) }
}
