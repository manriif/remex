package shuttle.client.compiler.block

import shuttle.client.compiler.instruction.PendingInstruction
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.client.dsl.BlockScope

internal interface Block<R> {

    val name: String
    val variables: VariableRegistry

    fun addOnCloseListener(listener: () -> Unit)

    fun addInstruction(resolver: PendingInstruction)

    fun <E : Any> child(
        name: String,
        interceptor: ReturnInterceptor<E>,
        returnMarker: Label
    ): Block<E>

    fun child(name: String): Block<R>

    fun marker(name: String, mark: Boolean = false): Label

    fun scoped(body: BlockScope<R>.() -> Unit)

    fun <T> scoped(body: BlockScope<R>.() -> T): Result<T>
}