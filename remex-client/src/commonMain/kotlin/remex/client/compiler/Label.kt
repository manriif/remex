package remex.client.compiler

import remex.client.compiler.block.Task

// Compilation creates every label, so its implementation is the only one.
internal sealed interface Label {

    val task: Task
    val isPlaced: Boolean

    fun place()
}
