package shuttle.client.compiler.reference.operand

import shuttle.client.compiler.reference.sealedOperand
import shuttle.adapter.SealedTwin
import shuttle.client.dsl.literal.NullLiterals
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.internal.instruction.NullLiteralInstruction
import shuttle.reference.Reference

// Pushes a leaf. A leaf of an absent nullable model has no reference, it is null, like Null.
// The twin of a case fills a sealed field, the only place a twin is a leaf, as a value of its case.
internal fun Reference?.emitLeaf(block: Block<*>) {
    when (this) {
        null, is NullLiterals -> block.addInstruction(NullLiteralInstruction)
        is SealedTwin<*, *> -> sealedOperand.emit(block)
        else -> referenceImpl.operand.emit(block)
    }
}
