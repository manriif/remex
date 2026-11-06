package shuttle.server.function

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.server.adapter.FunctionArgumentReader
import shuttle.server.adapter.FunctionResultWriter

// The receiver is the name of the type a function belongs to, null for a service function.
@ShuttleGeneratedApi
public interface ServerFunctionRegistrar {

    public fun create(
        receiver: String?,
        name: String,
        signature: Long,
        call: (arguments: FunctionArgumentReader, results: FunctionResultWriter) -> Unit
    )

    public fun create(
        receiver: String?,
        name: String,
        signature: Long,
        call: suspend (arguments: FunctionArgumentReader, results: FunctionResultWriter) -> Unit
    )
}