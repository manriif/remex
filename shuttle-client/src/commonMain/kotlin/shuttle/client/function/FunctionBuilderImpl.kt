package shuttle.client.function

import shuttle.closeable.UnsafeCloseableScope

internal class FunctionBuilderImpl<Input, InputRef, OutputRef, Output>(
    scope: FunctionScopeImpl<Input, InputRef, OutputRef, Output>,
    override val input: InputRef,
    override val output: OutputRef
) : FunctionBuilder<Input, InputRef, OutputRef, Output>,
    FunctionScope<Input, Output> by scope,
    UnsafeCloseableScope()