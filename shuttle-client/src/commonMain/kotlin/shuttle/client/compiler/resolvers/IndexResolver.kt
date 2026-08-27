package shuttle.client.compiler.resolvers

import shuttle.client.compiler.InstructionMarker
import shuttle.client.compiler.references.VariableImpl

internal class IndexResolver(
    private val variableIndexes: Map<VariableImpl<*>, Short>,
    private val instructionMarkerIndexes: Map<InstructionMarker, Short>
) {

    val VariableImpl<*>.index: Short
        get() = checkNotNull(variableIndexes[this]) {
            "Unreferenced variable $name"
        }

    val InstructionMarker.index: Short
        get() = checkNotNull(instructionMarkerIndexes[this]) {
            "Unreferenced instruction marker $name"
        }
}