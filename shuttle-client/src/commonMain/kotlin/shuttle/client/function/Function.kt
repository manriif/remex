package shuttle.client.function

import shuttle.client.invocable.Invocable

public sealed interface Function<Import : Any, Input : Any, Output : Any, Export : Any>:
    Invocable<Import, Export> {

    ///////////////////////////////////////////////////////////////////////////
    // Aliases
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Function that take an [Import] as [Input] but doesn't return an output.
     */
    public typealias Consumer<Import, Input> = Function<Import, Input, Unit, Unit>

    /**
     * Function that doesn't take an input but return an [Output] in the form of [Export].
     */
    public typealias Supplier<Export, Output> = Function<Unit, Unit, Output, Export>

    /**
     * Function that doesn't take an input and doesn't return an output.
     */
    public typealias Void = Function<Unit, Unit, Unit, Unit>
}