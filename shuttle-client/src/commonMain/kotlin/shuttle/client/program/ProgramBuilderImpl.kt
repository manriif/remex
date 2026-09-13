package shuttle.client.program

import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.block.BlockScopeImpl
import shuttle.client.compiler.reference.EvaluatedReference
import shuttle.client.compiler.reference.Reference.Evaluated
import shuttle.client.exports.Export
import shuttle.client.exports.Exporter

internal class ProgramBuilderImpl<Api>(
    private val scope: BlockScopeImpl,
    private val exporter: Exporter,
    override val api: Api,
) : ProgramBuilder<Api>,
    BlockScope by scope {

    ///////////////////////////////////////////////////////////////////////////
    // Export
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> Evaluated<T>.Export(): Export<T> = scope.notClosed {
        when (this) {
            is EvaluatedReference -> createExport(exporter, scope.block)
        }
    }
}