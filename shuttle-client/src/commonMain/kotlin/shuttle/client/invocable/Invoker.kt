package shuttle.client.invocable

internal interface Invoker {

    fun <Import, Input, Output, Export> execute(
        config: InvocableContext<Import, Input, Output, Export>,
        import: Import
    ): Invocation<Export>
}