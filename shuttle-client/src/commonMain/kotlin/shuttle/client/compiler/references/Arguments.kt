package shuttle.client.compiler.references

import shuttle.client.exports.ExportMap
import shuttle.client.exports.ExportMapper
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
    val export: Exp,
    val exportMapper: ExportMapper<Exp, Output>,
    val variables: Map<String, UninitializedVariable<*>>
) : ArgumentReference<Output>,
    Reference.Output<Output> {

    override fun createImporter() = ExportImporter<Output>(ExportMap(variables))
}

internal val UnitReference: Reference.Output<Unit> = OutputArgument(
    export = Unit,
    exportMapper = UnitExportMapper,
    variables = emptyMap()
)

///////////////////////////////////////////////////////////////////////////
// Primitive
///////////////////////////////////////////////////////////////////////////

internal class PrimitiveArgumentDelegate<T>(private val variable: ReadableVariable<T>):
    ArgumentReference<T> {

    override fun createImporter(): Importer<T> = PrimitiveImporter(variable)
}