package shuttle.client.invocable

internal abstract class InvocableImpl<Imports, Exports>(
    private val invoker: Invoker
) : Invocable<Imports, Exports> {

    abstract val context: InvocableContext<Imports, Exports>

    override fun invoke(imports: Imports): Invocation<Exports> = invoker.execute(context, imports)

    override fun toString(): String {
        TODO()
    }
}