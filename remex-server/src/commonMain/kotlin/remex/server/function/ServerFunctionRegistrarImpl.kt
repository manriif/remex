package remex.server.function

import remex.server.adapter.CallArgumentReader
import remex.server.adapter.FunctionResultWriter
import remex.utils.closeable.CloseableScope

internal class ServerFunctionRegistrarImpl<S>(
    private val functions: MutableList<RegisteredFunction<S>>,
    private val scope: CloseableScope
) : ServerFunctionRegistrar<S> {

    private fun add(
        receiver: String?,
        name: String,
        signature: Long,
        bind: (service: S) -> ServerFunction
    ) = scope.notClosed({ "Registrar is closed" }) {
        functions += RegisteredFunction(receiver, name, signature, alias = false, bind)
    }

    override fun alias(signature: Long, alias: Long, unknownInputs: Int) =
        scope.notClosed({ "Registrar is closed" }) {
            val function = functions.single { !it.alias && it.signature == signature }

            functions += RegisteredFunction(function.receiver, function.name, alias, alias = true) {
                when (val bound = function.bind(it)) {
                    is ServerFunction.Regular -> ServerFunction.Regular(unknownInputs, bound.call)
                    is ServerFunction.Suspend -> ServerFunction.Suspend(unknownInputs, bound.call)
                    is ServerFunction.Blocking -> ServerFunction.Blocking(unknownInputs, bound.call)
                }
            }
        }

    override fun register(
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

    override fun register(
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

    override fun registerBlocking(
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
