package shuttle.server.function

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.server.adapter.FunctionArgumentReader
import shuttle.server.adapter.ResultWriter

@ShuttleGeneratedApi
public interface ServerFunctionRegistrar {

    public fun create(
        name: String,
        signature: Long,
        call: (arguments: FunctionArgumentReader, results: ResultWriter) -> Unit
    )

    public fun create(
        name: String,
        signature: Long,
        call: suspend (arguments: FunctionArgumentReader, results: ResultWriter) -> Unit
    )
}