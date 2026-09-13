package shuttle.client.compiler.references

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.instructions.VariableInstructionResolver.Load
import shuttle.client.exports.CompositeExport
import shuttle.client.exports.Export
import shuttle.client.exports.ExportMap
import shuttle.client.exports.ExportMapper
import shuttle.client.exports.Exporter
import shuttle.client.exports.UnitExportMapper
import shuttle.client.imports.ExportImporter
import shuttle.client.imports.Importer
import shuttle.client.imports.PrimitiveImporter
import shuttle.client.imports.PullImporter
import shuttle.client.imports.PullMap
import shuttle.client.imports.PullResolver
import kotlin.reflect.KProperty1

internal sealed interface ArgumentReference<T> : Reference.Argument<T> {

    fun createImporter(): Importer<T>
}

internal sealed interface EvaluatedReference<T> : Reference.Evaluated<T> {

    fun createExport(
        exporter: Exporter,
        block: Block
    ): Export<T>
}

///////////////////////////////////////////////////////////////////////////
// Input
///////////////////////////////////////////////////////////////////////////

internal class ImportedInputArgument<Parent, Input, T>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val property: KProperty1<Input, T>,
) : ArgumentReference<T>,
    Reference.Input<T> {

    override fun createImporter() = PullImporter(pullMap, resolver[property])
}

internal class ExportedInputArgument<T>(private val exportMap: ExportMap) :
    ArgumentReference<T>,
    Reference.Input<T> {

    override fun createImporter() = ExportImporter<T>(exportMap)
}

///////////////////////////////////////////////////////////////////////////
// Output
///////////////////////////////////////////////////////////////////////////

internal class OutputArgument<Exp, Output>(
    private val export: Exp,
    private val exportMapper: ExportMapper<Exp, Output>,
    private val variables: Map<String, UninitializedVariable<*>>
) : ArgumentReference<Output>,
    EvaluatedReference<Output>,
    Reference.Output<Output> {

    override fun createImporter() = ExportImporter<Output>(ExportMap(variables))

    override fun createExport(exporter: Exporter, block: Block): Export<Output> = CompositeExport(
        export = export,
        mapper = exportMapper,
        exports = variables.map { (name, variable) ->
            exporter.export(name, variable.type, block) { block ->
                block.addInstruction(Load(variable))
            }
        }
    )

    override fun Equals(): Evaluation {
        TODO("Not yet implemented")
    }
}

internal val UnitReference: Reference.Output<Unit> = OutputArgument(
    export = Unit,
    exportMapper = UnitExportMapper,
    variables = emptyMap()
)

///////////////////////////////////////////////////////////////////////////
// Primitive
///////////////////////////////////////////////////////////////////////////

internal interface PrimitiveInternal<T> :
    ArgumentReference<T>,
    EvaluatedReference<T>,
    Reference.Primitive<T>

internal class PrimitiveInternalImpl<T>(private val variable: ReadableVariable<T>) :
    PrimitiveInternal<T> {

    override fun createImporter(): Importer<T> = PrimitiveImporter(variable)

    override fun createExport(
        exporter: Exporter,
        block: Block
    ): Export<T> = exporter.export(variable.name, variable.type, block) { block ->
        block.addInstruction(Load(variable))
    }

    override fun Equals(): Evaluation {
        TODO("Not yet implemented")
    }
}