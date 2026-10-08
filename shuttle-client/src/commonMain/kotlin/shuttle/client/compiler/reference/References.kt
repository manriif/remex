package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.primitive.PrimitiveMetadata
import shuttle.client.compiler.reference.PrimitiveReference.Companion.impl
import shuttle.client.compiler.reference.Reference.Primitive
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

internal sealed interface ReferenceInternal<T> : Reference<T> {

    fun createImporter(): Importer<T>
}

///////////////////////////////////////////////////////////////////////////
// Input
///////////////////////////////////////////////////////////////////////////

internal class ImportedInputReference<Parent, Input, T>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val property: KProperty1<Input, T>,
) : ReferenceInternal<T>,
    Reference.Input<T> {

    override fun createImporter() = PullImporter(pullMap, resolver[property])
}

internal class ExportedInputReference<T>(private val exportMap: ExportMap) :
    ReferenceInternal<T>,
    Reference.Input<T> {

    override fun createImporter() = ExportImporter<T>(exportMap)
}

///////////////////////////////////////////////////////////////////////////
// Output
///////////////////////////////////////////////////////////////////////////

internal class OutputReference<Exp, Output>(
    private val export: Exp,
    private val mapper: ExportMapper<Exp, Output>,
    private val variables: Map<String, Reference.Primitive<*, *>>
) : ReferenceInternal<Output>,
    Reference.Output<Output> {

    override fun createImporter() = ExportImporter<Output>(ExportMap(variables))

    fun toExport(exporter: Exporter, block: Block): Export<Output> = CompositeExport(
        export = export,
        mapper = mapper,
        exports = variables.map { (name, variable) ->
            variable.impl.run {
                exporter.export(block, source, name, metadata)
            }
        }
    )
}

internal val UnitReference: Reference.Output<Unit> = OutputReference(
    export = Unit,
    mapper = UnitExportMapper,
    variables = emptyMap()
)

///////////////////////////////////////////////////////////////////////////
// Primitives
///////////////////////////////////////////////////////////////////////////

internal interface PrimitiveReference<T, P : Primitive<T, P>> :
    ReferenceInternal<P>,
    Primitive<T, P>,
    StackValueSource.Owner {

    val metadata: PrimitiveMetadata<T, P>

    companion object {

        val <T, P : Primitive<T, P>> Primitive<T, P>.impl: PrimitiveReference<T, P>
            get() = when (this) {
                is PrimitiveReference -> this
            }

        val <T> Primitive<T, *>.impl: PrimitiveReference<T, *>
            get() = when (this) {
                is PrimitiveReference -> this
            }
    }
}

internal class PrimitiveReferenceImpl<T, P : Primitive<T, P>>(
    override val metadata: PrimitiveMetadata<T, P>,
    override val source: StackValueSource
) : PrimitiveReference<T, P> {

    override fun createImporter(): Importer<P> = PrimitiveImporter(this)
}