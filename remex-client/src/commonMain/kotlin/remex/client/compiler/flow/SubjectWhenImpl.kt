package remex.client.compiler.flow

import remex.client.compiler.block.Block
import remex.client.compiler.literal.LiteralScopeImpl
import remex.client.compiler.reference.equalsOf
import remex.client.compiler.reference.contains
import remex.client.compiler.reference.impl
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.flow.RangeWhenScope
import remex.client.dsl.flow.ReferenceWhenScope
import remex.client.dsl.flow.SubjectWhenScope
import remex.client.dsl.literal.LiteralScope
import remex.reference.BooleanReference
import remex.reference.CollectionReference
import remex.reference.Reference

// Each branch tests the subject, read once before, in order, like Kotlin's when.
internal open class ReferenceWhenImpl<R, V : Reference, T>(
    block: Block<R>,
    protected val subject: V
) : ReferenceWhenScope<R, V, T>,
    LiteralScope by LiteralScopeImpl,
    ConditionalFlow<R, T>(block) {

    override fun Equals(
        first: V,
        vararg rest: V,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = notClosed {
        branch(listOf(first, *rest).map { equalsOf(subject, it) }, body)
    }

    override fun In(
        first: CollectionReference<V>,
        vararg rest: CollectionReference<V>,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = notClosed {
        branch(listOf(first, *rest).map { it.impl.contains(subject) }, body)
    }

    // A branch is taken when any of its conditions holds.
    protected fun branch(
        conditions: List<BooleanReference>,
        body: @BlockDsl BlockScope<R>.() -> T
    ) {
        applyBranch(conditions.reduce { any, next -> any.impl.Or(next) }, body)
    }
}

// A subject with Kotlin values, turned into literals.
internal open class SubjectWhenImpl<R, V : Reference, K, T>(
    block: Block<R>,
    subject: V,
    protected val literal: (K) -> V
) : SubjectWhenScope<R, V, K, T>,
    ReferenceWhenImpl<R, V, T>(block, subject) {

    override fun Equals(
        first: K,
        vararg rest: K,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = notClosed {
        branch(listOf(first, *rest).map { equalsOf(subject, literal(it)) }, body)
    }
}

// A subject compared by order also takes ranges, within their bounds.
internal class RangeWhenImpl<R, V : Reference, K : Comparable<K>, T>(
    block: Block<R>,
    subject: V,
    literal: (K) -> V,
    private val within: (value: V, first: V, last: V) -> BooleanReference
) : RangeWhenScope<R, V, K, T>,
    SubjectWhenImpl<R, V, K, T>(block, subject, literal) {

    override fun In(
        first: ClosedRange<K>,
        vararg rest: ClosedRange<K>,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = notClosed {
        val ranges = listOf(first, *rest)
        branch(ranges.map { within(subject, literal(it.start), literal(it.endInclusive)) }, body)
    }
}
