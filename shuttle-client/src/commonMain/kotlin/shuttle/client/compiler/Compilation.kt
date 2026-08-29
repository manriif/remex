@file:OptIn(ExperimentalTypeInference::class)

package shuttle.client.compiler

import shuttle.client.compiler.references.VariableContainer
import kotlin.experimental.ExperimentalTypeInference

internal interface Compilation<Imports> {

    val name: String
    val variables: VariableContainer<Imports>
    val currentBlock: Block
}