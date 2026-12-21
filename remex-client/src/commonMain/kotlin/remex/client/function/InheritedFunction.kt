package remex.client.function

import remex.adapter.Adapter
import remex.annotation.RemexGeneratedApi
import remex.client.invocable.Invocable
import remex.client.invocable.InvocableFunction
import remex.client.invocable.InvocableImpl.Companion.impl
import remex.client.invocable.InvocableProgram

/**
 * Returns the invocable of the same service function for the direct call of a resource that
 * inherits the function. The function is a member of a handle marker that the marker of the
 * resource extends. A handle never leaves the server, so the resource crosses in its place,
 * through [input]. The generated API calls it.
 */
@RemexGeneratedApi
public fun <Input, Import, Export : Any, Output> Invocable<*, *, Export, Output>.inherited(
    input: Adapter<Input, Import>
): Invocable<Input, Import, Export, Output> = when (val function = impl) {
    is InvocableFunction -> function.inherited(input)
    is InvocableProgram<*, *, *, *, *> -> error("A resource only inherits a service function")
}
