package shuttle.client.compiler.instructions

import shuttle.client.compiler.Block
import shuttle.client.compiler.variables.VariableBase

internal class SymbolResolver(
    private val variableIndexes: Map<VariableBase<*>, Short>,
    private val blockIndexes: Map<Block.Marker, Short>
) {

    val VariableBase<*>.index: Short
        get() = checkNotNull(variableIndexes[this]) {
            "Unreferenced variable $name"
        }

    val Block.Marker.index: Short
        get() = checkNotNull(blockIndexes[this]) {
            "Unreferenced instruction marker $name"
        }
}