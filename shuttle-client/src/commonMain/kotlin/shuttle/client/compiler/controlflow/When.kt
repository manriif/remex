package shuttle.client.compiler.controlflow

import shuttle.client.compiler.evaluation.Evaluation

public sealed interface When {

    public sealed interface Else

    @IgnorableReturnValue
    public operator fun Evaluation.invoke(block: () -> Unit): Else

    public fun Else(block: () -> Unit): Else
}