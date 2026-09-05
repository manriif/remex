package shuttle.client.compiler.references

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

    fun <T> createImported(
        name: String,
        type: ValueType<T>
    ): ImportedVariable<T>

    fun <T> createExported(
        name: String,
        type: ValueType<T>
    ): ExportedVariable<T>
}