@file:OptIn(ExperimentalTypeInference::class)

package shuttle.client.compiler

import shuttle.client.compiler.references.ImportedVariable
import shuttle.client.compiler.references.InitializedVariable
import shuttle.client.compiler.references.UninitializedVariable
import shuttle.client.compiler.references.Variable
import shuttle.client.import.ImportMapper
import shuttle.value.Value
import shuttle.value.ValueType
import kotlin.experimental.ExperimentalTypeInference

internal interface Compilation<Imports> {

    val name: String
    val currentBlock: Block

    ///////////////////////////////////////////////////////////////////////////
    // Variables
    ///////////////////////////////////////////////////////////////////////////

    fun <T> createInitializedVariable(
        name: String,
        initialValue: Value<T>
    ): InitializedVariable<Imports, T>

    fun <T> createImportedVariable(
        name: String,
        type: ValueType<T>,
        mapper: ImportMapper<Imports, T>
    ): ImportedVariable<Imports, T>

    fun <T> createExportedVariable(
        name: String,
        type: ValueType<T>
    ): Variable.Exported<Imports, T>

    ///////////////////////////////////////////////////////////////////////////
    // Nesting
    ///////////////////////////////////////////////////////////////////////////

    fun <ChildImports, R> child(
        name: String,
        exports: MutableList<UninitializedVariable<Imports, *>>,
        block: Compilation<ChildImports>.() -> R
    ): R
}