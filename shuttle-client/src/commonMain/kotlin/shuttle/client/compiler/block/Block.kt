package shuttle.client.compiler.block

import shuttle.client.compiler.variable.VariableRegistry
import shuttle.client.dsl.BlockScope
import shuttle.instruction.Instruction

internal interface Block<R> {

    val name: String
    val task: Task
    val variables: VariableRegistry

    fun addOnCloseListener(listener: () -> Unit)

    fun addInstruction(instruction: Instruction)

    fun addInstruction(delegate: HasInstruction)

    fun addInstruction(provider: InstructionResolver.() -> Instruction)

    fun <E : Any> child(
        name: String,
        interceptor: ReturnInterceptor<E>,
        returnLabel: Label
    ): Block<E>

    fun child(name: String, exitHandler: ExitHandler? = null): Block<R>

    // Creates a child block that runs in a new task.
    fun task(name: String): Block<R>

    fun label(name: String, place: Boolean = false): Label

    // Jumps to the label, running the exit handlers of the blocks left on the way.
    fun jump(label: Label)

    fun scoped(body: BlockScope<R>.() -> Unit)

    fun <T> scoped(body: BlockScope<R>.() -> T): Result<T>
}