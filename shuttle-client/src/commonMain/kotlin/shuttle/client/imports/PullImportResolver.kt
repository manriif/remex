package shuttle.client.imports

import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class PullImportResolver<Input>(private val pullMap: PullMap<Input>) :
    ImportResolver<Input> {

    override fun <T> import(property: KProperty1<Input, T>): ResolvableImport<Input, T> =
        PullResolvableImport(pullMap, property)

    override fun <T> import(
        property: KProperty1<Input, T>,
        type: ValueType<T>
    ): ResolvedImport<Input, T> = PullResolvedImport(pullMap, property, type)
}