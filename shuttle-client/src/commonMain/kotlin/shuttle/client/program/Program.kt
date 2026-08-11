package shuttle.client.program

import shuttle.client.invocable.Invocable

public sealed interface Program<Imports : Any, Exports : Any> : Invocable<Imports, Exports>