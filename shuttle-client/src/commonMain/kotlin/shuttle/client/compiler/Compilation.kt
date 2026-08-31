@file:OptIn(ExperimentalTypeInference::class)

package shuttle.client.compiler

import shuttle.client.compiler.variables.ConstantVariable
import shuttle.client.compiler.variables.ImportedVariable
import shuttle.client.compiler.variables.InitializedVariable
import shuttle.client.compiler.variables.VariableBase
import shuttle.value.Value
import shuttle.value.ValueType
import kotlin.experimental.ExperimentalTypeInference

internal interface Compilation {

    val name: String
    val currentBlock: Block

    ///////////////////////////////////////////////////////////////////////////
    // Variables
    ///////////////////////////////////////////////////////////////////////////

    fun <T> createConstantVariable(
        name: String,
        value: Value<T>
    ): ConstantVariable<T>

    fun <T> createInitializedVariable(
        name: String,
        initialValue: Value<T>
    ): InitializedVariable<T>

    fun <T> createImportedVariable(
        name: String,
        type: ValueType<T>
    ): ImportedVariable<T>

    fun <T> createExportedVariable(
        name: String,
        type: ValueType<T>
    ): VariableBase.Exported<T>

    ///////////////////////////////////////////////////////////////////////////
    // Nesting
    ///////////////////////////////////////////////////////////////////////////

    fun <R> named(
        name: String,
        block: Compilation.() -> R
    ): R
}