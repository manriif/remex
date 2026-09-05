package shuttle.client.imports

import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ImportResolver<Parent, Input>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val name: String? = null
) {

    fun <T> import(property: KProperty1<Input, T>) = ResolvableImport(
        pullMap = pullMap,
        resolver = resolver,
        property = property,
        name = name
    )

    fun <T> import(
        property: KProperty1<Input, T>,
        type: ValueType<T>
    ) = ResolvedImport(
        pullMap = pullMap,
        resolver = resolver,
        property = property,
        name = name,
        type = type,
    )
}