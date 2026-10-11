package shuttle.client.compiler.variable

import shuttle.value.Value
import shuttle.value.ValueType

internal interface VariableRegistry {

    fun <T> createConstant(
        name: String,
        value: Value<T>
    ): ConstantVariable<T>

    fun <T> createInitialized(
        name: String,
        initialValue: Value<T>
    ): InitializedVariable<T>

    fun <T> createUninitialized(
        name: String,
        type: ValueType<T>
    ): UninitializedVariable<T>
}