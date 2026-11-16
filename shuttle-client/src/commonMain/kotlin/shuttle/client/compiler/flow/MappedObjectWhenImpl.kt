package shuttle.client.compiler.flow

import shuttle.adapter.Mapper
import shuttle.adapter.SealedObjectMapper
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.reference.contains
import shuttle.client.compiler.reference.equalsOf
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.transfer
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.flow.SealedObjectWhenScope
import shuttle.reference.CollectionReference
import shuttle.reference.CompositeReference

// A when on a sealed hierarchy of objects a composite maps. The transfer of the subject, read once
// before, is compared in order with what the composite maps each object of a branch to.
internal class MappedObjectWhenImpl<R, M : Any, P : Mapper<M, *>, T>(
    block: Block<R>,
    private val subject: CompositeReference<M, P>,
    private val objects: SealedObjectMapper<M>,
    private val literal: (M) -> CompositeReference<M, P>
) : SealedObjectWhenScope<R, M, CompositeReference<M, P>, T>,
    ConditionalFlow<R, T>(block) {

    override fun Is(first: M, vararg rest: M, body: @BlockDsl BlockScope<R>.() -> T) = notClosed {
        val positions = listOf(first, *rest).flatMap { objects.positions(it) }
        branch(positions.map { objects.objects[it] }, body)
    }

    override fun Equals(
        first: M,
        vararg rest: M,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = notClosed {
        branch(listOf(first, *rest), body)
    }

    override fun In(
        first: CollectionReference<CompositeReference<M, P>>,
        vararg rest: CollectionReference<CompositeReference<M, P>>,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = notClosed {
        val condition = listOf(first, *rest)
            .map { it.impl.contains(subject) }
            .reduce { any, next -> any.impl.Or(next) }

        applyBranch(condition, body)
    }

    private fun branch(values: List<M>, body: @BlockDsl BlockScope<R>.() -> T) {
        val condition = values
            .map { equalsOf(subject.transfer, literal(it).transfer) }
            .reduce { any, next -> any.impl.Or(next) }

        applyBranch(condition, body)
    }
}
