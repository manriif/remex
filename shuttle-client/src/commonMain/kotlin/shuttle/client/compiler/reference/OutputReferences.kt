package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.variable.UninitializedVariable
import shuttle.client.exports.CompositeExport
import shuttle.client.exports.Export
import shuttle.client.exports.ExportMap
import shuttle.client.exports.ExportMapper
import shuttle.client.exports.Exporter
import shuttle.client.exports.UnitExportMapper
import shuttle.client.imports.ExportImporter
import kotlin.collections.component1
import kotlin.collections.component2

internal class OutputReference<Exp, Output>(
    private val export: Exp,
    private val mapper: ExportMapper<Exp, Output>,
    private val variables: Map<String, UninitializedVariable<*>>
) : ReferenceInternal<Output>,
    Reference.Output<Output> {

    override fun createImporter() = ExportImporter<Output>(ExportMap(variables))

    fun toExport(exporter: Exporter, block: Block): Export<Output> = CompositeExport(
        export = export,
        mapper = mapper,
        exports = variables.map { (name, variable) ->
            exporter.export(name, variable.type, block, variable)
        }
    )
}

internal val UnitReference: Reference.Output<Unit> = OutputReference(
    export = Unit,
    mapper = UnitExportMapper,
    variables = emptyMap()
)