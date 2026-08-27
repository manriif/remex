@file:OptIn(ExperimentalTypeInference::class)

package shuttle.client.compiler

import shuttle.client.compiler.references.ImportVariable
import shuttle.client.compiler.references.LocalVariable
import shuttle.client.external.ImportResolver
import shuttle.value.Value
import kotlin.experimental.ExperimentalTypeInference

internal interface Compilation<Imports> {

    val id: Int
    val currentBranch: Node.Branch

    ///////////////////////////////////////////////////////////////////////////
    // Variables
    ///////////////////////////////////////////////////////////////////////////

    fun <T> createVariable(
        name: String,
        initialValue: Value<T>
    ): LocalVariable<T>

    fun <T> createVariable(
        name: String,
        resolver: ImportResolver<Imports, T>
    ): ImportVariable<Imports, T>

    ///////////////////////////////////////////////////////////////////////////
    // Nesting
    ///////////////////////////////////////////////////////////////////////////

    /**
     * TODO: Imports to I resolver
     */
    fun <I> nested(): Compilation<I>
}