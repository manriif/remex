package shuttle.client.program

import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.block.BlockScopeImpl
import shuttle.client.compiler.reference.OutputReference
import shuttle.client.compiler.reference.PrimitiveReference.Companion.impl
import shuttle.client.compiler.reference.Reference.Output
import shuttle.client.compiler.reference.Reference.Primitive
import shuttle.client.exports.Export
import shuttle.client.exports.Exporter

internal class ProgramBuilderImpl<Api>(
    private val scope: BlockScopeImpl,
    private val exporter: Exporter,
    override val api: Api
) : ProgramBuilder<Api>,
    BlockScope by scope {

    ///////////////////////////////////////////////////////////////////////////
    // Exports
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> Export(reference: Output<T>): Export<T> = scope.notClosed {
        when (reference) {
            is OutputReference<*, T> -> reference.toExport()
        }
    }

    override fun <T, P : Primitive<T, P>> Export(reference: P): Export<T> = scope.notClosed {
        reference.impl.run {
            exporter.export(scope.block, source, "export", metadata)
        }
    }
}