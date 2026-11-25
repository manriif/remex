package remex.client.compiler.flow

import remex.client.dsl.flow.DoWhileCondition
import remex.client.dsl.reference.Condition
import kotlin.jvm.JvmInline

@JvmInline
internal value class DoWhileConditionImpl(val condition: Condition) : DoWhileCondition