package shuttle.client.compiler.block

import shuttle.client.compiler.instruction.InstructionResolver
import shuttle.client.compiler.variable.VariableRegistry

internal interface Block<R> {

    val name: String
    val variables: VariableRegistry

    fun addOnCloseListener(listener: () -> Unit)

    fun addInstruction(resolver: InstructionResolver)

    fun <E : Any> detached(
        name: String,
        interceptor: ReturnInterceptor<E>,
        returnMarker: BlockMarker
    ): Block<E>

    fun detached(name: String): Block<R>

    fun marker(name: String, mark: Boolean = false): BlockMarker

    fun scoped(body: BlockScope<R>.() -> Unit)

    fun <T> scoped(body: BlockScope<R>.() -> T): Result<T>
}