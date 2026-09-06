package shuttle.client.compiler.references

import shuttle.client.exports.Export
import shuttle.client.exports.Exporter
import shuttle.client.exports.UnitExporter
import shuttle.client.imports.ImportResolver
import shuttle.client.imports.ResolvableImportResolver
import shuttle.client.imports.PullMap
import shuttle.client.imports.PullResolver
import kotlin.reflect.KProperty1

internal sealed interface TraversableReference<T>: Reference.Traversable<T> {

    fun createResolver(): ImportResolver<T>
}

///////////////////////////////////////////////////////////////////////////
// Resolvable
///////////////////////////////////////////////////////////////////////////

internal class ResolvableReference<Parent, Input, T>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val property: KProperty1<Input, T>,
    private val name: String?
) : TraversableReference<T>,
    Reference.Resolvable<T> {

    override fun createResolver(): ImportResolver<T> = ResolvableImportResolver(
        pullMap = pullMap,
        resolver = resolver[property],
        name = name
    )
}

///////////////////////////////////////////////////////////////////////////
// Resolved
///////////////////////////////////////////////////////////////////////////

internal class ResolvedReference<Input, Exp, Output>(
    val export: Exp,
    val exporter: Exporter<Exp, Output>,
    val exports: Map<Export<*>, UninitializedVariable<*>>
) : TraversableReference<Input>,
    Reference.Resolved<Input> {

    override fun createResolver(): ImportResolver<Input> {
        TODO("Not yet implemented")
    }
}

internal val UnitReference: Reference.Resolved<Unit> = ResolvedReference(
    export = Unit,
    exporter = UnitExporter,
    exports = emptyMap()
)