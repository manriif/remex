package shuttle.client.compiler.reference

import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class PrimitiveProperty<Parent, T, P: Reference<T>>(
    val property: KProperty1<Parent, T>,
    val type: ValueType<T>,
    val primitiveConstructor: (ReadableVariable<T>) -> P
)