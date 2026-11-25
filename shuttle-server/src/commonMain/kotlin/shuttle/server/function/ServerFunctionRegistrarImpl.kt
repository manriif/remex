package shuttle.server.function

import shuttle.server.adapter.CallArgumentReader
import shuttle.server.adapter.FunctionResultWriter
import shuttle.utils.closeable.CloseableScope

internal class ServerFunctionRegistrarImpl<S>(
    private val functions: MutableList<ServiceFunction<S>>,
    private val scope: CloseableScope
) : ServerFunctionRegistrar<S> {

    private fun add(
        receiver: String?,
        name: String,
        signature: Long,
        bind: (service: S) -> ServerFunction
    ) = scope.notClosed({ "Registrar is closed" }) {
        functions += ServiceFunction(receiver, name, signature, bind)
    }

    override fun create(
        receiver: String?,
        name: String,
        signature: Long,
        call: (service: S, arguments: CallArgumentReader, results: FunctionResultWriter) -> Unit
    ) {
        add(receiver, name, signature) { service ->
            ServerFunction.Regular { arguments, results ->
                call(service, arguments, results)
            }
        }
    }

    override fun create(
        receiver: String?,
        name: String,
        signature: Long,
        call: suspend (
            service: S,
            arguments: CallArgumentReader,
            results: FunctionResultWriter
        ) -> Unit
    ) {
        add(receiver, name, signature) { service ->
            ServerFunction.Suspend { arguments, results ->
                call(service, arguments, results)
            }
        }
    }

    override fun createBlocking(
        receiver: String?,
        name: String,
        signature: Long,
        call: suspend (
            service: S,
            arguments: CallArgumentReader,
            results: FunctionResultWriter,
            blocking: BlockingCall
        ) -> Unit
    ) {
        add(receiver, name, signature) { service ->
            ServerFunction.Blocking { arguments, results, blocking ->
                call(service, arguments, results, blocking)
            }
        }
    }
}
