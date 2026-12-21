package remex.client.compiler.block

import remex.client.compiler.reference.leavesOf
import remex.client.dsl.ExpressionScope
import remex.reference.CompositeReference
import remex.stdlib.DurationMapper
import kotlin.time.Duration

/**
 * What the parts of a scope share: the block they write into, and whether the scope is still open,
 * which it is until its block ends.
 */
internal interface ScopeContext<R : Any> : ExpressionScope<R> {

    val scopeBlock: Block<R>

    /**
     * The block a variable is read and written in when used.
     */
    val currentBlock: CurrentBlock

    fun checkOpen()
}

internal inline fun <T> ScopeContext<*>.notClosed(block: () -> T): T {
    checkOpen()
    return block()
}

/**
 * A duration as the leaves of its transfer: the seconds, then the nanoseconds.
 */
internal fun ScopeContext<*>.emitDuration(duration: CompositeReference<Duration, DurationMapper>) =
    leavesOf(duration).forEach { it.operand.emit(scopeBlock) }
