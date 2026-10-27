package shuttle.server.fault

import shuttle.server.adapter.ResultWriter

// A service fault, generated for each fault the service declares.
public interface ServerFault<Model : Any> {

    public val name: String
    public val signature: Long

    // The fault data when the throwable is this fault, null otherwise.
    public fun deconstruct(throwable: Throwable): Model?

    public fun write(model: Model, results: ResultWriter)
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

public fun <Model : Any> ServerFault(
    name: String,
    signature: Long,
    deconstruct: (throwable: Throwable) -> Model?,
    write: (model: Model, results: ResultWriter) -> Unit
): ServerFault<Model> = ServerFaultImpl(name, signature, deconstruct, write)

private class ServerFaultImpl<Model : Any>(
    override val name: String,
    override val signature: Long,
    private val deconstructor: (Throwable) -> Model?,
    private val writer: (Model, ResultWriter) -> Unit
) : ServerFault<Model> {

    override fun deconstruct(throwable: Throwable): Model? = deconstructor(throwable)

    override fun write(model: Model, results: ResultWriter) = writer(model, results)
}
