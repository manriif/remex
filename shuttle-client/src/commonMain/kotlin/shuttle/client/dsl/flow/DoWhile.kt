@file:Suppress("FunctionName")

package shuttle.client.dsl.flow

import shuttle.client.dsl.reference.BooleanReference

public interface DoWhile {

    public fun While(condition: BooleanReference)
}