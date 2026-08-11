package shuttle.client.invocable

internal abstract class InvocableImpl<Imports, Inputs, Outputs, Exports>(
    private val invoker: Invoker
) : Invocable<Imports, Exports> {

    abstract val context: InvocableContext<Imports, Inputs, Outputs, Exports>

    override fun invoke(imports: Imports): Invocation<Exports> = invoker.execute(context, imports)

    override fun toString(): String {
        TODO()
    }
}