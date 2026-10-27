package shuttle.server.function

import shuttle.server.adapter.ArgumentReader
import shuttle.server.adapter.ResultWriter

// A service function, generated for each function the service declares.
public interface ServerFunction {

    public val name: String
    public val signature: Long

    // Reads the input, calls the implementation and writes its output.
    public suspend fun call(arguments: ArgumentReader, results: ResultWriter)
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

public fun ServerFunction(
    name: String,
    signature: Long,
    call: suspend (arguments: ArgumentReader, results: ResultWriter) -> Unit
): ServerFunction = ServerFunctionImpl(name, signature, call)

private class ServerFunctionImpl(
    override val name: String,
    override val signature: Long,
    private val block: suspend (ArgumentReader, ResultWriter) -> Unit
) : ServerFunction {

    override suspend fun call(arguments: ArgumentReader, results: ResultWriter) =
        block(arguments, results)
}
