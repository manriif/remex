package shuttle.client.program

import shuttle.closeable.UnsafeCloseableScope

internal class ProgramBuilderImpl<Functions, Import, Input, Output, Export>(
    val scope: BodyScopeImpl<Import, Export>,
    override val functions: Functions,
    override val input: Input,
    override val output: Output
) : ProgramBuilder<Functions, Import, Input, Output, Export>,
    BodyScope<Import, Export> by scope,
    UnsafeCloseableScope()