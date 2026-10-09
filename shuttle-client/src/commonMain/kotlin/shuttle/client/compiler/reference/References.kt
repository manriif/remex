package shuttle.client.compiler.reference

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.primitive.PrimitiveMetadata
import shuttle.client.compiler.reference.Reference.Primitive
import shuttle.client.exports.CompositeExport
import shuttle.client.exports.Export
import shuttle.client.exports.ExportMap
import shuttle.client.exports.ExportMapper
import shuttle.client.exports.ExportMapperPropertyScope
import shuttle.client.exports.LabelledExport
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
/*
internal class ImportedInputReference<Parent, Input, T>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val property: KProperty1<Input, T>,
) : ReferenceInternal<T>,
    Reference.Input<T> {

    override fun createImporter() = PullImporter(pullMap, resolver[property])
}

internal class ExportedInputReference<T>(private val exportMap: ExportMap<T>) :
    ReferenceInternal<T>,
    Reference.Input<T> {

    override fun createImporter() = ExportImporter(exportMap)
}*/

///////////////////////////////////////////////////////////////////////////
// Output
///////////////////////////////////////////////////////////////////////////

internal class OutputReference<E, Output>(
    private val export: E,
    private val mapper: ExportMapper<E, Output>,
    private val exportReferences: Map<LabelledExport<*>, Primitive<*, *>>
) : ReferenceInternal<Output>,
    Reference.Output<Output> {

    override fun createImporter(): Importer<Output> = ExportImporter(buildMap {
        ExportMapperPropertyScope(export, exportReferences, this).use { scope ->
            mapper.run { scope.associate() }
        }
    })

    fun toExport(): Export<Output> = CompositeExport(export, mapper)

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        val unit: Reference.Output<Unit> = OutputReference(
            export = Unit,
            mapper = UnitExportMapper,
            exportReferences = emptyMap()
        )
    }
}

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
    }
}

internal class PrimitiveReferenceImpl<T, P : Primitive<T, P>>(
    override val metadata: PrimitiveMetadata<T, P>,
    override val source: StackValueSource
) : PrimitiveReference<T, P> {

    override fun createImporter(): Importer<P> = PrimitiveImporter(this)
}