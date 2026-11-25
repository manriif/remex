package remex.client.compiler.reference.operand

import remex.client.compiler.reference.sealedOperand
import remex.adapter.SealedTwin
import remex.client.dsl.literal.NullLiterals
import remex.client.compiler.block.Block
import remex.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import remex.internal.instruction.NullLiteralInstruction
import remex.reference.Reference

// Pushes a leaf. A leaf of an absent nullable model has no reference, it is null, like Null.
// The twin of a case fills a sealed field, the only place a twin is a leaf, as a value of its case.
internal fun Reference?.emitLeaf(block: Block<*>) {
    when (this) {
        null, is NullLiterals -> block.addInstruction(NullLiteralInstruction)
        is SealedTwin<*, *> -> sealedOperand.emit(block)
        else -> referenceImpl.operand.emit(block)
    }
}
