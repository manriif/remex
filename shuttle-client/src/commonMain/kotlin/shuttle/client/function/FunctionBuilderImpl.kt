package shuttle.client.function

import shuttle.closeable.UnsafeCloseableScope

internal class FunctionBuilderImpl<Input, InputRef, OutputRef, Output>(
    val scope: FunctionScopeImpl<Input, Output>,
    override val input: InputRef,
    override val output: OutputRef
) : FunctionBuilder<Input, InputRef, OutputRef, Output>,
    FunctionScope<Input, Output> by scope,
    UnsafeCloseableScope()