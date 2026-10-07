package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.instruction.VariableInstructionResolver.Load
import shuttle.client.compiler.variable.UninitializedVariable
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
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal sealed interface ReferenceInternal<T> : Reference<T> {

    fun createImporter(): Importer<T>
}

internal sealed interface ExportableReference<T> {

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
) : ReferenceInternal<T>,
    Reference.Input<T> {

    override fun createImporter() = PullImporter(pullMap, resolver[property])
}

internal class ExportedInputArgument<T>(private val exportMap: ExportMap) :
    ReferenceInternal<T>,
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
) : ReferenceInternal<Output>,
    ExportableReference<Output>,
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
}

internal val UnitReference: Reference.Output<Unit> = OutputArgument(
    export = Unit,
    exportMapper = UnitExportMapper,
    variables = emptyMap()
)

///////////////////////////////////////////////////////////////////////////
// Primitive
///////////////////////////////////////////////////////////////////////////

internal interface PrimitiveReference<T> :
    ReferenceInternal<T>,
    ExportableReference<T>,
    Reference.Primitive<T>,
    StackValueSource.Owner {

    companion object {

        val <T> Reference.Primitive<T>.impl: PrimitiveReference<T>
            get() = when (this) {
                is PrimitiveReference -> this
            }
    }
}

internal class PrimitiveReferenceImpl<T>(override val source: StackValueSource) :
    PrimitiveReference<T> {

    override fun createImporter(): Importer<T> = PrimitiveImporter(this)

    override fun createExport(
        exporter: Exporter,
        block: Block
    ): Export<T> = exporter.export(variable.name, variable.type, block, this)
}

internal class PrimitiveProperty<Parent, T, P : Reference<T>>(
    val property: KProperty1<Parent, T>,
    val type: ValueType<T>,
    val constructor: (StackValueSource) -> P
)