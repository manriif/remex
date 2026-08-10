package shuttle.client.function

import shuttle.client.reference.Reference
import shuttle.client.reference.Variable

public interface FunctionScope<Input, Output> {

    ///////////////////////////////////////////////////////////////////////////
    // Variables
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> variable(input: Reference.Input<Input, T>): Variable.Input<T>

    public fun <T> variable(output: Reference.Output<Output, T>): Variable.Output<T>

    public fun <T> Variable.Output<T>.assign(value: Variable.Output<T>)

    ///////////////////////////////////////////////////////////////////////////
    // Functions
    ///////////////////////////////////////////////////////////////////////////

    public operator fun <I : Any, IR : Any, OR : Any, O : Any> Function<I, IR, OR, O>.invoke(
        input: Reference.FunctionInput<Input, I>
    ): Reference.FunctionOutput<Output, O>

    public operator fun <O: Any, R : Any> Function.Output<*, R>.invoke(): Variable.FunctionOutput<R>

    public operator fun Function.Void.invoke()

    ///////////////////////////////////////////////////////////////////////////
    // Control flow
    ///////////////////////////////////////////////////////////////////////////
}