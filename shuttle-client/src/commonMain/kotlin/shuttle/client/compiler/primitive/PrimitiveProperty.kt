package shuttle.client.compiler.primitive

import shuttle.client.compiler.reference.ReadableVariable
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class PrimitiveProperty<Parent, T, P: Primitive<T>>(
    val property: KProperty1<Parent, T>,
    val type: ValueType<T>,
    val primitiveConstructor: (ReadableVariable<T>) -> P
)