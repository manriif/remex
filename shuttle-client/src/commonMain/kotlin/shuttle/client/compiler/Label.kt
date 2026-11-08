package shuttle.client.compiler

import shuttle.client.compiler.block.Task

// Compilation creates every label, so its implementation is the only one.
internal sealed interface Label {

    val task: Task
    val isPlaced: Boolean

    fun place()
}
