package shuttle.client.compiler.instructions

import shuttle.client.compiler.Block
import shuttle.client.compiler.references.Variable

internal class SymbolResolver(
    private val variableIndexes: Map<Variable<*, *>, Short>,
    private val blockIndexes: Map<Block.Marker, Short>
) {

    val Variable<*, *>.index: Short
        get() = checkNotNull(variableIndexes[this]) {
            "Unreferenced variable $name"
        }

    val Block.Marker.index: Short
        get() = checkNotNull(blockIndexes[this]) {
            "Unreferenced instruction marker $name"
        }
}