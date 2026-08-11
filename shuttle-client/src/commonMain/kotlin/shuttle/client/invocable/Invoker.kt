package shuttle.client.invocable

internal interface Invoker {

    fun <Imports, Inputs, Outputs, Exports> execute(
        config: InvocableContext<Imports, Inputs, Outputs, Exports>,
        import: Imports
    ): Invocation<Exports>
}