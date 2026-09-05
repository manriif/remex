package shuttle.client.compiler.references

import shuttle.client.exports.Export
import shuttle.client.exports.Exporter
import shuttle.client.exports.UnitExporter
import shuttle.client.imports.ImportResolver
import shuttle.client.imports.NestedPullResolver
import shuttle.client.imports.PullMap
import shuttle.client.imports.PullResolver
import kotlin.reflect.KProperty1

///////////////////////////////////////////////////////////////////////////
// Resolvable
///////////////////////////////////////////////////////////////////////////

internal class ResolvableReference<Parent, Input, T>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val property: KProperty1<Input, T>,
    private val name: String?
) : Reference.Resolvable<T> {

    fun nestedResolver(): ImportResolver<Parent, T> = ImportResolver(
        pullMap = pullMap,
        resolver = NestedPullResolver(resolver, property),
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
) : Reference.Resolved<Input>

///////////////////////////////////////////////////////////////////////////
// Unit
///////////////////////////////////////////////////////////////////////////

internal val UnitReference: Reference.Resolved<Unit> = ResolvedReference(
    export = Unit,
    exporter = UnitExporter,
    exports = emptyMap()
)