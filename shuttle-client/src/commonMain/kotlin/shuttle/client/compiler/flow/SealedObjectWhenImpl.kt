package shuttle.client.compiler.flow

import shuttle.adapter.SealedObjectMapper
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.reference.impl
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.flow.SealedObjectWhenScope
import shuttle.client.dsl.position
import shuttle.instruction.SwitchJumpInstruction
import shuttle.reference.CollectionReference
import shuttle.reference.SealedObjectReference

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

    override fun Is(vararg values: M, body: @BlockDsl BlockScope<R>.() -> T) = notClosed {
        branch(values.flatMap { objects.positions(it) }, body)
    }

    override fun Equals(vararg values: M, body: @BlockDsl BlockScope<R>.() -> T) = notClosed {
        branch(values.map { objects.map(it) }, body)
    }

    override fun In(
        vararg collections: CollectionReference<SealedObjectReference<M>>,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = notClosed { branch(collections, body) }
}
