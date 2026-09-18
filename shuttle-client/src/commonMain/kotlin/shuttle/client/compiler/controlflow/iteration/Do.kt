@file:Suppress("FunctionName")

package shuttle.client.compiler.controlflow.iteration

import shuttle.client.compiler.evaluation.Evaluation

public sealed interface Do {

    public fun While(evaluation: Evaluation)
}