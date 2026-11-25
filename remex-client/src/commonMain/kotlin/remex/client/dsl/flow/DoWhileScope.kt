@file:Suppress("FunctionName")

package remex.client.dsl.flow

import remex.client.dsl.BlockScope
import remex.client.dsl.reference.Condition

public interface DoWhileScope<R> : BlockScope<R> {

    public fun While(condition: Condition): DoWhileCondition
}