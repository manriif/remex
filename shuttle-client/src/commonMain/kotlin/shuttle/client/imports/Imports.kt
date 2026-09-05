package shuttle.client.imports

import shuttle.client.compiler.references.ReadableVariable
import shuttle.client.compiler.references.ResolvableReference
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ResolvableImport<Parent, Input, T>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val property: KProperty1<Input, T>,
    private val name: String?
) : Import.Resolvable<T> {

    fun createReference(name: String) = ResolvableReference(
        pullMap = pullMap,
        property = property,
        resolver = resolver,
        name = this.name?.let { "${it}.${name}" } ?: name
    )
}

internal class ResolvedImport<Parent, Input, T>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val property: KProperty1<Input, T>,
    private val name: String?,
    private val type: ValueType<T>
) : Import.Resolved<T> {

    fun createVariable(name: String): ReadableVariable<T> = pullMap.createVariable(
        name = this.name?.let { "${it}.${name}" } ?: name,
        type = type,
        resolver = NestedPullResolver(resolver, property)
    )
}