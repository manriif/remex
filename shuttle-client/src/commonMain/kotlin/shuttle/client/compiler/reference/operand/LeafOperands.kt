package shuttle.client.compiler.reference.operand

import shuttle.client.dsl.literal.NullLiterals
import shuttle.client.compiler.block.Block
import shuttle.client.dsl.reference.Reference
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.instruction.NullLiteralInstruction
import shuttle.primitive.Primitive

// Pushes a leaf. A leaf of an absent nullable model has no reference, it is null, like Null.
internal fun Primitive?.emitLeaf(block: Block<*>) {
    if (this == null || this is NullLiterals) {
        block.addInstruction(NullLiteralInstruction)
    } else {
        (this as Reference).referenceImpl.operand.emit(block)
    }
}
