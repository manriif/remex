package shuttle.client.compiler.references

import shuttle.client.exports.ExportMap
import shuttle.client.exports.Exporter
import shuttle.client.exports.NamedExport
import shuttle.client.exports.UnitExporter
import shuttle.client.imports.ExportImportResolver
import shuttle.client.imports.ImportResolver
import shuttle.client.imports.PullImportResolver
import shuttle.client.imports.PullMap
import shuttle.client.imports.PullResolver
import kotlin.reflect.KProperty1

internal sealed interface ArgumentReference<T> : Reference.Argument<T> {

    fun createResolver(): ImportResolver<T>
}

///////////////////////////////////////////////////////////////////////////
// Input
///////////////////////////////////////////////////////////////////////////

internal class ImportedInputArgument<Parent, Input, T>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val property: KProperty1<Input, T>,
    private val name: String?
) : ArgumentReference<T>,
    Reference.Input<T> {

    override fun createResolver(): ImportResolver<T> = PullImportResolver(
        pullMap = pullMap,
        resolver = resolver[property],
        name = name
    )
}

internal class ExportedInputArgument<T>(private val exportMap: ExportMap) :
    ArgumentReference<T>,
    Reference.Input<T> {

    override fun createResolver(): ImportResolver<T> = ExportImportResolver(exportMap)
}

///////////////////////////////////////////////////////////////////////////
// Output
///////////////////////////////////////////////////////////////////////////

internal class OutputArgument<Exp, Output>(
    val export: Exp,
    val exporter: Exporter<Exp, Output>,
    val propertyExports: Map<String, NamedExport<*>>,
    val exportVariables: Map<NamedExport<*>, UninitializedVariable<*>>
) : ArgumentReference<Output>,
    Reference.Output<Output> {

    override fun createResolver(): ImportResolver<Output> = ExportImportResolver(
        exportMap = ExportMap(exportVariables.mapKeys { it.key.name })
    )
}

internal val UnitReference: Reference.Output<Unit> = OutputArgument(
    export = Unit,
    exporter = UnitExporter,
    exportVariables = emptyMap(),
    propertyExports = emptyMap()
)