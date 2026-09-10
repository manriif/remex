@file:Suppress("FunctionName")

package shuttle.client.compiler.controlflow

import shuttle.client.compiler.evaluation.Evaluatable

public sealed interface Do {

    public fun While(evaluatable: Evaluatable)
}