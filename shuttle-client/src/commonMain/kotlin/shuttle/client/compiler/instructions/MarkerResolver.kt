package shuttle.client.compiler.instructions

import shuttle.client.compiler.Block

internal class MarkerResolver(private val blockIndexes: Map<Block.Marker, Short>) {

    val Block.Marker.index: Short
        get() = checkNotNull(blockIndexes[this]) {
            "Unreferenced instruction marker $name"
        }
}