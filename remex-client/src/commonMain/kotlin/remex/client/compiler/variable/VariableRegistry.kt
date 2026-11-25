package remex.client.compiler.variable

import remex.internal.value.Value
import remex.internal.value.ValueType

internal interface VariableRegistry {

    fun <T : Any> createConstant(
        name: String,
        value: Value<T>
    ): ConstantVariable<T>

    fun <T> createLocal(
        name: String,
        type: ValueType<T>,
        temporary: Boolean = false
    ): LocalVariable<T>

    fun <T : Any> literal(value: Value<T>): ConstantVariable<T>
}