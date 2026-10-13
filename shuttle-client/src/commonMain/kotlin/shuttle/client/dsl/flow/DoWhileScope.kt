@file:Suppress("FunctionName")

package shuttle.client.dsl.flow

import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.reference.Condition

public interface DoWhileScope<R> : BlockScope<R> {

    public fun While(condition: Condition): DoWhileCondition
}