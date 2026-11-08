package shuttle.client.compiler.reference.operand

import shuttle.client.dsl.literal.NullLiterals
import shuttle.client.compiler.block.Block
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.instruction.NullLiteralInstruction
import shuttle.reference.Reference

// Pushes a leaf. A leaf of an absent nullable model has no reference, it is null, like Null.
internal fun Reference?.emitLeaf(block: Block<*>) {
    if (this == null || this is NullLiterals) {
        block.addInstruction(NullLiteralInstruction)
    } else {
        referenceImpl.operand.emit(block)
    }
}
