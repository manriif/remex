package remex.server.function

import remex.annotation.RemexGeneratedApi
import remex.server.adapter.CallArgumentReader
import remex.server.adapter.FunctionResultWriter

/**
 * Registers the functions of a service. A call gets the instance of the service that its session
 * bound.
 *
 * The receiver of each function is the name of the type that the function belongs to, or `null`
 * for a function of the service itself.
 */
@RemexGeneratedApi
public interface ServerFunctionRegistrar<Service> {

    /**
     * Registers a regular function, called without suspending.
     */
    public fun register(
        receiver: String?,
        name: String,
        signature: Long,
        call: (
            service: Service,
            arguments: CallArgumentReader,
            results: FunctionResultWriter
        ) -> Unit
    )

    /**
     * Registers a suspend function.
     */
    public fun register(
        receiver: String?,
        name: String,
        signature: Long,
        call: suspend (
            service: Service,
            arguments: CallArgumentReader,
            results: FunctionResultWriter
        ) -> Unit
    )

    /**
     * Registers [alias], the signature of the function of [signature] as an older client knows
     * it, without its [unknownInputs] last inputs, which have defaults.
     */
    public fun alias(signature: Long, alias: Long, unknownInputs: Int)

    /**
     * Registers a blocking function, whose call runs its implementation through [BlockingCall].
     */
    public fun registerBlocking(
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
