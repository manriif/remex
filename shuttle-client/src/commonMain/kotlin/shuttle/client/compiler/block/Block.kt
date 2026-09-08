package shuttle.client.compiler.block

import shuttle.client.compiler.instructions.InstructionResolver
import shuttle.client.compiler.references.VariableRegistry

internal interface Block {

    val name: String
    val variables: VariableRegistry

    fun addCloseable(closeable: AutoCloseable)

    fun addInstruction(resolver: InstructionResolver)

    fun <R> blocked(
        marker: BlockMarker,
        block: BlockScope.(Block) -> R
    ): R
}