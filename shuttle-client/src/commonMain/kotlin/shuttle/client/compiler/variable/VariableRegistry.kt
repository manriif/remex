package shuttle.client.compiler.variable

import shuttle.value.Value
import shuttle.value.ValueType

internal interface VariableRegistry {

    fun <T : Any> createConstant(
        name: String,
        value: Value.Builtin<T>
    ): ConstantVariable<T>

    fun <T> createLocal(
        name: String,
        type: ValueType<T>,
        temporary: Boolean = false
    ): LocalVariable<T>

    fun stringLiteral(value: String): ConstantVariable<String>
}