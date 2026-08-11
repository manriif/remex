package shuttle.client.program

import shuttle.closeable.UnsafeCloseableScope

internal class ProgramBuilderImpl<Functions, Imports, Inputs, Outputs, Exports>(
    val scope: BodyScopeImpl<Imports, Exports>,
    override val functions: Functions,
    override val inputs: Inputs,
    override val outputs: Outputs
) : ProgramBuilder<Functions, Imports, Inputs, Outputs, Exports>,
    BodyScope<Imports, Exports> by scope,
    UnsafeCloseableScope()