package shuttle.client.compiler

import shuttle.client.compiler.variable.ConstantVariable
import shuttle.client.compiler.variable.LocalVariable
import shuttle.value.Value
import shuttle.value.ValueType
import kotlin.reflect.KClass

internal interface CompilationRegistry {

    fun getAndIncrementLimit(
        type: KClass<*>,
        limitMessage: () -> String
    ): Short

    fun <T> createConstant(
        name: String,
        value: Value.Primitive<T>
    ): ConstantVariable<T>

    fun <T> createLocal(
        name: String,
        type: ValueType<T>
    ): LocalVariable<T>
}