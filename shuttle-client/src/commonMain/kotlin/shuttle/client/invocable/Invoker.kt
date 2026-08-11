package shuttle.client.invocable

internal interface Invoker {

    fun <Imports, Exports> execute(
        config: InvocableContext<Imports, Exports>,
        import: Imports
    ): Invocation<Exports>
}