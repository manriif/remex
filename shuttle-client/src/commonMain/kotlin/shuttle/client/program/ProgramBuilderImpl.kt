package shuttle.client.program

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.references.OutputArgument
import shuttle.client.compiler.references.ReadableVariable
import shuttle.client.compiler.references.Reference.Exportable
import shuttle.client.compiler.references.Reference.Readable
import shuttle.client.exports.CompositeExport
import shuttle.client.exports.Export
import shuttle.client.exports.Exporter
import shuttle.client.imports.BoundImport
import shuttle.client.imports.Import
import shuttle.closeable.CloseableScope
import kotlin.reflect.KProperty

internal class ProgramBuilderImpl<Api>(
    private val block: Block,
    blockScope: BlockScope,
    private val scope: CloseableScope,
    private val exporter: Exporter,
    override val api: Api,
) : ProgramBuilder<Api>,
    BlockScope by blockScope {

    override fun <T> Import<T>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Readable<T> = scope.notClosed {
        when (this) {
            is BoundImport<T> -> getOrCreateVariable(block, property.name)
        }
    }

    override fun <T> Exportable<T>.export(): Export<T> = scope.notClosed {
        when (this) {
            is ReadableVariable -> {
                block.addInstruction(VariableInstructionResolver.Load(this))
                exporter.export(block, name, type)
            }

            is OutputArgument<*, T> -> CompositeExport(
                export = export,
                mapper = exportMapper,
                exports = variables.map { (name, value) ->
                    block.addInstruction(VariableInstructionResolver.Load(value))
                    exporter.export(block, name, value.type)
                }
            )
        }
    }
}