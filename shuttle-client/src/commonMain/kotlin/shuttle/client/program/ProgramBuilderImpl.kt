package shuttle.client.program

import shuttle.closeable.UnsafeCloseableScope

internal class ProgramBuilderImpl<Functions, Imports, Exports>(
    val scope: FrameScopeImpl<Imports, Exports>,
    override val functions: Functions,
) : ProgramBuilder<Functions, Imports, Exports>,
    FrameScope<Imports, Exports> by scope,
    UnsafeCloseableScope() {

    override fun exit(): Nothing {
        TODO("Not yet implemented")
    }
}