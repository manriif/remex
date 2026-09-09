package shuttle.client.compiler.block

import shuttle.client.compiler.instructions.InstructionResolver
import shuttle.client.compiler.references.VariableRegistry

internal interface Block {

    val name: String
    val variables: VariableRegistry

    fun addOnCloseListener(listener: () -> Unit)

    fun addInstruction(resolver: InstructionResolver)

    fun detached(name: String): Block

    fun marker(name: String): BlockMarker

    fun <R> scoped(body: BlockScope.() -> R): R
}