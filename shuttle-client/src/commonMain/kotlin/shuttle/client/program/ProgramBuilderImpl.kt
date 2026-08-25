package shuttle.client.program

import shuttle.closeable.UnsafeCloseableScope

internal class ProgramBuilderImpl<Functions, Imports, Exports>(
    val scope: ProgramScopeImpl<Imports, Exports>,
    override val functions: Functions,
) : ProgramBuilder<Functions, Imports, Exports>,
    ProgramScope<Imports, Exports> by scope,
    UnsafeCloseableScope() {

    override fun exit(): Nothing {
        TODO("Not yet implemented")
    }
}