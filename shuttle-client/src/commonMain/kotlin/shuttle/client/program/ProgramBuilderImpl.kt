package shuttle.client.program

import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.block.BlockScopeImpl

internal class ProgramBuilderImpl<Export, Api>(
    private val scope: BlockScopeImpl<Export>,
    override val api: Api
) : ProgramBuilder<Export, Api>,
    BlockScope<Export> by scope