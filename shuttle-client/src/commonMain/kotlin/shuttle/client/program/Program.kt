package shuttle.client.program

import shuttle.client.invocable.Invocable

public sealed interface Program<Imports : Any, Inputs : Any, Outputs : Any, Exports : Any> :
    Invocable<Imports, Exports> {

    ///////////////////////////////////////////////////////////////////////////
    // Aliases
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Program that take an [Imports] as [Inputs] but doesn't return an output.
     */
    public typealias Consumer<Imports, Inputs> = Program<Imports, Inputs, Unit, Unit>

    /**
     * Program that doesn't take an input but return an [Outputs] in the form of [Exports].
     */
    public typealias Supplier<Exports, Outputs> = Program<Unit, Unit, Outputs, Exports>

    /**
     * Program that doesn't take an input and doesn't return an output.
     */
    public typealias Void = Program<Unit, Unit, Unit, Unit>
}