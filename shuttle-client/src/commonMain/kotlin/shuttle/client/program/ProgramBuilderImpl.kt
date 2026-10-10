package shuttle.client.program

import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.block.BlockScopeImpl

internal class ProgramBuilderImpl<Api>(
    private val scope: BlockScopeImpl,
    override val api: Api
) : ProgramBuilder<Api>,
    BlockScope by scope