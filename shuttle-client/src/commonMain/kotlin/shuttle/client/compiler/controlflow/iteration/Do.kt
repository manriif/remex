@file:Suppress("FunctionName")

package shuttle.client.compiler.controlflow.iteration

import shuttle.client.compiler.evaluation.BooleanReference

public sealed interface Do {

    public fun While(evaluation: BooleanReference)
}