package shuttle.client.function

public interface FunctionBuilder<Input, InputRef, OutputRef, Output> :
    FunctionScope<Input, Output> {

    public val input: InputRef
    public val output: OutputRef
}