@file:OptIn(ExperimentalTypeInference::class)

package shuttle.client.compiler

import shuttle.client.compiler.references.VariableRegistry
import kotlin.experimental.ExperimentalTypeInference

internal interface Compilation {

    val name: String
    val variables: VariableRegistry
    val currentBlock: Block

    ///////////////////////////////////////////////////////////////////////////
    // Nesting
    ///////////////////////////////////////////////////////////////////////////

    fun <R> nested(
        name: String,
        block: Compilation.() -> R
    ): R
}