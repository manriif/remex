package shuttle.client.compiler.flow

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.equalsOf
import shuttle.client.compiler.reference.contains
import shuttle.client.compiler.reference.impl
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.flow.RangeWhenScope
import shuttle.client.dsl.flow.ReferenceWhenScope
import shuttle.client.dsl.flow.SubjectWhenScope
import shuttle.client.dsl.literal.LiteralScope
import shuttle.reference.BooleanReference
import shuttle.reference.CollectionReference
import shuttle.reference.Reference

// Each branch tests the subject, read once before, in order, like Kotlin's when.
internal open class ReferenceWhenImpl<R, V : Reference, T>(
    block: Block<R>,
    protected val subject: V
) : ReferenceWhenScope<R, V, T>,
    LiteralScope by LiteralScopeImpl,
    ConditionalFlow<R, T>(block) {

    override fun Equals(vararg references: V, body: @BlockDsl BlockScope<R>.() -> T) =
        notClosed { branch(references.map { equalsOf(subject, it) }, body) }

    override fun In(
        vararg collections: CollectionReference<V>,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = notClosed {
        branch(collections.map { it.impl.contains(subject) }, body)
    }

    // A branch is taken when any of its conditions holds.
    protected fun branch(
        conditions: List<BooleanReference>,
        body: @BlockDsl BlockScope<R>.() -> T
    ) {
        require(conditions.isNotEmpty()) { "A branch takes at least one condition" }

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

    override fun Equals(vararg values: K, body: @BlockDsl BlockScope<R>.() -> T) = notClosed {
        branch(values.map { equalsOf(subject, literal(it)) }, body)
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

    override fun In(vararg ranges: ClosedRange<K>, body: @BlockDsl BlockScope<R>.() -> T) =
        notClosed {
            branch(
                ranges.map { within(subject, literal(it.start), literal(it.endInclusive)) },
                body
            )
        }
}
