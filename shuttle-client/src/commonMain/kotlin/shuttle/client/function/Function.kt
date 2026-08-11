package shuttle.client.function

import shuttle.client.invocable.Invocable

public sealed interface Function<Imports : Any, Exports : Any> : Invocable<Imports, Exports>