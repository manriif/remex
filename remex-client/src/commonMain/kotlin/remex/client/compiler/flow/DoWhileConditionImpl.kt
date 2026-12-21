package remex.client.compiler.flow

import remex.client.dsl.BlockScope
import remex.client.dsl.flow.DoWhileCondition
import remex.client.dsl.reference.Condition
import kotlin.jvm.JvmInline

/**
 * The condition that ends the body of a `Do`, run where the loop tests it.
 */
@JvmInline
internal value class DoWhileConditionImpl<R>(
    val condition: BlockScope<R>.() -> Condition
) : DoWhileCondition
