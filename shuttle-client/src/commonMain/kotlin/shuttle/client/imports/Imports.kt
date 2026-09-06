package shuttle.client.imports

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.references.ReadableVariable
import shuttle.client.compiler.references.Reference
import shuttle.client.compiler.references.ResolvableReference
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

///////////////////////////////////////////////////////////////////////////
// Resolvable
///////////////////////////////////////////////////////////////////////////

internal sealed interface ResolvableImport<T>: Import.Resolvable<T> {

    fun createReference(name: String): Reference.Resolvable<T>
}

internal class PullResolvableImport<Parent, Input, T>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val property: KProperty1<Input, T>,
    private val name: String?
) : ResolvableImport<T> {

    override fun createReference(name: String) = ResolvableReference(
        pullMap = pullMap,
        property = property,
        resolver = resolver,
        name = this.name?.let { "${it}.${name}" } ?: name
    )
}

///////////////////////////////////////////////////////////////////////////
// Resolved
///////////////////////////////////////////////////////////////////////////

internal sealed interface ResolvedImport<T> : Import.Resolved<T> {

    fun createVariable(
        compilation: Compilation,
        name: String
    ): ReadableVariable<T>
}

internal class PullResolvedImport<Parent, Input, T>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val property: KProperty1<Input, T>,
    private val name: String?,
    private val type: ValueType<T>
) : ResolvedImport<T> {

    override fun createVariable(
        compilation: Compilation,
        name: String
    ): ReadableVariable<T> = pullMap.createVariable(
        compilation = compilation,
        name = this.name?.let { "${it}.${name}" } ?: name,
        type = type,
        resolver = resolver[property]
    )
}

internal class ReadResolvedImport<T>(
    private val variable: ReadableVariable<T>
): ResolvedImport<T> {

}