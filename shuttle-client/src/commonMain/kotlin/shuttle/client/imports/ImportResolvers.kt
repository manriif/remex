package shuttle.client.imports

import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal interface ImportResolver<Input> {

    fun <T> import(property: KProperty1<Input, T>): ResolvableImport<T>

    fun <T> import(
        property: KProperty1<Input, T>,
        type: ValueType<T>
    ): ResolvedImport<T>
}

///////////////////////////////////////////////////////////////////////////
// Implementations
///////////////////////////////////////////////////////////////////////////

internal class ResolvableImportResolver<Parent, Input>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val name: String? = null
) : ImportResolver<Input> {

    override fun <T> import(property: KProperty1<Input, T>) = PullResolvableImport(
        pullMap = pullMap,
        resolver = resolver,
        property = property,
        name = name
    )

    override fun <T> import(
        property: KProperty1<Input, T>,
        type: ValueType<T>
    ): ResolvedImport<T> = PullResolvedImport(
        pullMap = pullMap,
        resolver = resolver,
        property = property,
        name = name,
        type = type,
    )
}

internal class ResolvedImportResolver<Input>(

): ImportResolver<Input> {

    override fun <T> import(property: KProperty1<Input, T>): ResolvableImport<T> {
        TODO("Not yet implemented")
    }

    override fun <T> import(
        property: KProperty1<Input, T>,
        type: ValueType<T>
    ): ResolvedImport<T> {
        TODO("Not yet implemented")
    }
}