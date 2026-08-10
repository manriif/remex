package shuttle.client.program

import shuttle.client.invocable.Invocable

public sealed interface Program<Import : Any, Input : Any, Output : Any, Export : Any> :
    Invocable<Import, Export> {

    ///////////////////////////////////////////////////////////////////////////
    // Aliases
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Program that take an [Import] as [Input] but doesn't return an output.
     */
    public typealias Consumer<Import, Input> = Program<Import, Input, Unit, Unit>

    /**
     * Program that doesn't take an input but return an [Output] in the form of [Export].
     */
    public typealias Supplier<Export, Output> = Program<Unit, Unit, Output, Export>

    /**
     * Program that doesn't take an input and doesn't return an output.
     */
    public typealias Void = Program<Unit, Unit, Unit, Unit>
}