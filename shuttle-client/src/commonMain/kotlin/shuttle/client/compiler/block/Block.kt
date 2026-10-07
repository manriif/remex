package shuttle.client.compiler.block

import shuttle.client.compiler.instruction.InstructionResolver
import shuttle.client.compiler.variable.VariableRegistry

internal interface Block {

    val name: String
    val variables: VariableRegistry

    fun addOnCloseListener(listener: () -> Unit)

    fun addInstruction(resolver: InstructionResolver)

    fun detached(name: String): Block

    fun marker(name: String, mark: Boolean = false): BlockMarker

    fun scoped(body: BlockScope.() -> Unit)

    fun <T> scoped(body: BlockScope.() -> T): Result<T>
}