package shuttle.client.invocable

internal abstract class InvocableImpl<Import, Input, Output, Export>(
    private val invoker: Invoker
) : Invocable<Import, Export> {

    abstract val context: InvocableContext<Import, Input, Output, Export>

    override fun invoke(import: Import): Invocation<Export> = invoker.execute(context, import)

    override fun toString(): String {
        TODO()
    }
}