package remex.client.compiler.flow

import remex.adapter.SealedObjectMapper
import remex.client.compiler.block.Block
import remex.client.compiler.reference.impl
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.flow.SealedObjectWhenScope
import remex.client.dsl.position
import remex.internal.instruction.SwitchJumpInstruction
import remex.reference.CollectionReference
import remex.reference.SealedObjectReference

// A when on the position of the object.
internal class SealedObjectWhenImpl<R, M : Any, T>(
    block: Block<R>,
    override val subject: SealedObjectReference<M>,
    private val objects: SealedObjectMapper<M>
) : SealedObjectWhenScope<R, M, SealedObjectReference<M>, T>,
    SwitchWhenImpl<R, SealedObjectReference<M>, T>(block) {

    override fun emitSwitched() = subject.position.impl.operand.emit(block)

    override fun switch(first: Int, targets: List<Short>, default: Short) =
        SwitchJumpInstruction(first, targets, default)

    override fun Is(first: M, vararg rest: M, body: @BlockDsl BlockScope<R>.() -> T) = notClosed {
        branch(listOf(first, *rest).flatMap { objects.positions(it) }, body)
    }

    override fun Equals(
        first: M,
        vararg rest: M,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = notClosed {
        branch(listOf(first, *rest).map { objects.map(it) }, body)
    }

    override fun In(
        first: CollectionReference<SealedObjectReference<M>>,
        vararg rest: CollectionReference<SealedObjectReference<M>>,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = notClosed { branchIn(listOf(first, *rest), body) }
}
