package shuttle.client.function

import shuttle.client.reference.Reference
import shuttle.client.reference.Variable

public interface FunctionScope<Input, Output> {

    ///////////////////////////////////////////////////////////////////////////
    // Variables
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> variable(input: Reference.Input<Input, T>): Variable<T>

    public fun <T> variable(output: Reference.Output<Output, T>): Variable.Mutable<T>

    public fun <T> Variable.Mutable<T>.assign(value: Variable<T>)

    ///////////////////////////////////////////////////////////////////////////
    // Procedures
    ///////////////////////////////////////////////////////////////////////////

    public operator fun Function.Void.invoke()

    public operator fun <R : Any> Function.Output<*, R>.invoke(): Variable<R>

    public operator fun <I : Any, IR: Any, OR : Any, O: Any> Function<I, IR, OR, O>.invoke(
        input: Reference.Raw<Input, I>
    ): Variable<OR>

    ///////////////////////////////////////////////////////////////////////////
    // Control flow
    ///////////////////////////////////////////////////////////////////////////
}