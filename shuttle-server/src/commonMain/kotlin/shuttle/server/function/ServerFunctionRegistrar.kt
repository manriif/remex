package shuttle.server.function

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.server.adapter.CallArgumentReader
import shuttle.server.adapter.FunctionResultWriter

// The receiver is the name of the type a function belongs to, null for a service function.
// A call gets the instance of the service its session bound.
@ShuttleGeneratedApi
public interface ServerFunctionRegistrar<Service> {

    public fun create(
        receiver: String?,
        name: String,
        signature: Long,
        call: (
            service: Service,
            arguments: CallArgumentReader,
            results: FunctionResultWriter
        ) -> Unit
    )

    public fun create(
        receiver: String?,
        name: String,
        signature: Long,
        call: suspend (
            service: Service,
            arguments: CallArgumentReader,
            results: FunctionResultWriter
        ) -> Unit
    )

    // A blocking function, whose call runs its implementation through the blocking call.
    public fun createBlocking(
        receiver: String?,
        name: String,
        signature: Long,
        call: suspend (
            service: Service,
            arguments: CallArgumentReader,
            results: FunctionResultWriter,
            blocking: BlockingCall
        ) -> Unit
    )
}
