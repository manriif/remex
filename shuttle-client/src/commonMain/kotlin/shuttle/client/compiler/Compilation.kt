@file:OptIn(ExperimentalTypeInference::class)

package shuttle.client.compiler

import shuttle.client.compiler.references.ExportVariable
import shuttle.client.compiler.references.ImportVariable
import shuttle.client.compiler.references.LocalVariable
import shuttle.client.external.Exporter
import shuttle.client.external.Importer
import shuttle.value.ValueType
import kotlin.experimental.ExperimentalTypeInference

internal interface Compilation<Imports> {

    val name: String
    val currentBlock: Block

    ///////////////////////////////////////////////////////////////////////////
    // Variables
    ///////////////////////////////////////////////////////////////////////////

    fun <T> createVariable(
        name: String,
        type: ValueType<T>,
        initialValue: T
    ): LocalVariable<Imports, T>

    fun <T> createVariable(
        name: String,
        importer: Importer<Imports, T>
    ): ImportVariable<Imports, T>

    fun <T> createVariable(
        name: String,
        exporter: Exporter<T>
    ): ExportVariable<Imports, T>
}