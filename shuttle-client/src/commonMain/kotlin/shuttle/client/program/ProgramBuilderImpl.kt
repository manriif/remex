package shuttle.client.program

import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.block.BlockScopeImpl
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.references.OutputArgument
import shuttle.client.compiler.references.ReadableVariable
import shuttle.client.compiler.references.Reference.Exportable
import shuttle.client.exports.CompositeExport
import shuttle.client.exports.Export
import shuttle.client.exports.Exporter
import shuttle.client.imports.BoundImport
import shuttle.client.imports.Import
import kotlin.reflect.KProperty

internal class ProgramBuilderImpl<Api>(
    private val scope: BlockScopeImpl,
    private val exporter: Exporter,
    override val api: Api,
) : ProgramBuilder<Api>,
    BlockScope by scope {

    ///////////////////////////////////////////////////////////////////////////
    // Import / Export
    ///////////////////////////////////////////////////////////////////////////

    override fun <P> Import<P>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): P = scope.notClosed {
        when (this) {
            is BoundImport<P> -> getOrCreatePrimitive(scope.block, property.name)
        }
    }

    override fun <T> Exportable<T>.export(): Export<T> = scope.notClosed {
        when (this) {
            is ReadableVariable -> {
                scope.block.addInstruction(VariableInstructionResolver.Load(this))
                exporter.export(scope.block, name, type)
            }

            is OutputArgument<*, T> -> CompositeExport(
                export = export,
                mapper = exportMapper,
                exports = variables.map { (name, value) ->
                    scope.block.addInstruction(VariableInstructionResolver.Load(value))
                    exporter.export(scope.block, name, value.type)
                }
            )
        }
    }
}