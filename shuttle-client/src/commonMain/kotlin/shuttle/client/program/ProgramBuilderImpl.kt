package shuttle.client.program

import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.block.BlockScopeImpl
import shuttle.client.compiler.reference.OutputReference
import shuttle.client.compiler.reference.PrimitiveReference.Companion.impl
import shuttle.client.compiler.reference.Reference
import shuttle.client.exports.Export
import shuttle.client.exports.Exporter

internal class ProgramBuilderImpl<Api>(
    private val scope: BlockScopeImpl,
    private val exporter: Exporter,
    private val name: String,
    override val api: Api
) : ProgramBuilder<Api>,
    BlockScope by scope {

    private var exportCount = 0

    override fun <T> Reference.Output<T>.Export(): Export<T> = scope.notClosed {
        when (this) {
            is OutputReference<*, T> -> toExport(exporter, scope.block)
        }
    }

    override fun <T, P : Reference.Primitive<T, P>> P.Export(): Export<T> = scope.notClosed {
        impl.run {
            exporter.export(scope.block, source, "${name}_export_${exportCount++}", metadata)
        }
    }
}