package shuttle.client.function

import shuttle.client.invocable.Invocable

public sealed interface Function<Imports : Any, Inputs : Any, Outputs : Any, Exports : Any>:
    Invocable<Imports, Exports> {

    ///////////////////////////////////////////////////////////////////////////
    // Aliases
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Function that take an [Imports] as [Inputs] but doesn't return an output.
     */
    public typealias Consumer<Imports, Inputs> = Function<Imports, Inputs, Unit, Unit>

    /**
     * Function that doesn't take an input but return an [Outputs] in the form of [Exports].
     */
    public typealias Supplier<Exports, Outputs> = Function<Unit, Unit, Outputs, Exports>

    /**
     * Function that doesn't take an input and doesn't return an output.
     */
    public typealias Void = Function<Unit, Unit, Unit, Unit>
}