@file:Suppress("FunctionName")

package shuttle.client.compiler.controlflow

import shuttle.client.compiler.evaluation.Evaluation

public interface If {

    @IgnorableReturnValue
    public fun Elif(evaluation: Evaluation, block: () -> Unit): If

    public fun Else(block: () -> Unit)
}