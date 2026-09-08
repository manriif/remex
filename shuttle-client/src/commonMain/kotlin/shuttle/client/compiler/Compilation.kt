@file:OptIn(ExperimentalTypeInference::class)

package shuttle.client.compiler

import kotlin.experimental.ExperimentalTypeInference

internal interface Compilation {

    val name: String

    ///////////////////////////////////////////////////////////////////////////
    // Naming
    ///////////////////////////////////////////////////////////////////////////

    fun <R> named(
        name: String,
        block: (Compilation) -> R
    ): R
}