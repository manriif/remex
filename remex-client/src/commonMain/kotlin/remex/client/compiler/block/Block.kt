package remex.client.compiler.block

import remex.client.compiler.Label
import remex.client.compiler.SourceFrame
import remex.client.compiler.variable.VariableRegistry
import remex.client.dsl.BlockScope
import remex.internal.instruction.Instruction

internal interface Block<R> {

    val name: String
    val task: Task
    val variables: VariableRegistry

    /**
     * The frames of the statement adding the next instructions, shared by every block of the
     * program.
     */
    var frame: SourceFrame?

    fun addOnCloseListener(listener: () -> Unit)

    fun addInstruction(instruction: Instruction)

    fun addInstruction(provider: InstructionResolver.() -> Instruction)

    fun <E : Any> child(
        name: String,
        interceptor: ReturnInterceptor<E>,
        returnLabel: Label
    ): Block<E>

    fun child(name: String, exitHandler: ExitHandler? = null): Block<R>

    /**
     * Creates a child block that runs in a new task, which may suspend unless it is the body of a
     * lambda that is not suspend.
     */
    fun task(name: String, suspending: Boolean = true): Block<Nothing>

    fun label(name: String, place: Boolean = false): Label

    /**
     * Defines a lambda the program creates once, here, held by a local of this block. Every call
     * passing it gets that one while the block is open.
     */
    fun define(lambda: Function<*>, name: String)

    /**
     * The latest definition of the lambda in the open blocks.
     */
    fun definition(lambda: Function<*>): LambdaDefinition?

    /**
     * Jumps to the label, running the exit handlers of the blocks left on the way.
     */
    fun jump(label: Label)

    fun scoped(body: BlockScope<R>.() -> Unit)

    fun <T> scoped(body: BlockScope<R>.() -> T): Result<T>

    /**
     * Runs [body] like [scoped] as long as it writes nothing in this block, like a lazy argument
     * that stays an expression. Null when [body] writes, which stops it before its first write.
     */
    fun <T> probe(body: BlockScope<R>.() -> T): T?
}