package shuttle.client.imports

import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal interface ImportResolver<Input> {

    fun <T> import(property: KProperty1<Input, T>): ResolvableImport<Input, T>

    fun <T> import(
        property: KProperty1<Input, T>,
        type: ValueType<T>
    ): ResolvedImport<Input, T>
}