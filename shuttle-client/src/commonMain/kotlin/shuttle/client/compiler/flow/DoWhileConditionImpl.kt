package shuttle.client.compiler.flow

import shuttle.client.dsl.flow.DoWhileCondition
import shuttle.client.dsl.reference.Condition
import kotlin.jvm.JvmInline

@JvmInline
internal value class DoWhileConditionImpl(val condition: Condition) : DoWhileCondition