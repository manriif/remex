package shuttle.client.service

import shuttle.client.fault.CatchableImpl
import shuttle.client.fault.ClientFaultRegistrarImpl
import shuttle.client.function.ClientFunctionRegistrarImpl
import shuttle.client.invocable.Invoker
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.utils.closeable.UnsafeCloseableScope
import shuttle.getAndIncrementChecking

internal class ClientServiceRegistrarImpl(
    private val idGenerator: ProgramIdentifierGenerator,
    private val services: MutableList<RegisteredService>,
    private val invoker: Invoker
) : ClientServiceRegistrar,
    UnsafeCloseableScope() {

    private val registeredServiceIds = mutableSetOf<String>()
    private var nextNamespaceId: Short = 0

    override fun <Service> register(
        id: String,
        factory: ClientServiceFactory<Service>
    ): Service = notClosed({ "Registrar is closed" }) {
        check(registeredServiceIds.add(id)) {
            "Service $id is already registered"
        }

        val namespace = getAndIncrementChecking(::nextNamespaceId) {
            "Reached the maximum number of services"
        }

        val functionSignatures = mutableListOf<NamedSignature>()
        val faults = mutableListOf<CatchableImpl<*, *>>()

        val service = UnsafeCloseableScope().use { scope ->
            factory.create(
                ClientServiceRegistrarsImpl(
                    functions = ClientFunctionRegistrarImpl(
                        idGenerator = idGenerator,
                        invoker = invoker,
                        signatures = functionSignatures,
                        namespace = namespace,
                        scope = scope,
                    ),
                    faults = ClientFaultRegistrarImpl(
                        faults = faults,
                        namespace = namespace,
                        scope = scope
                    )
                )
            )
        }

        services.add(
            RegisteredService(
                id = id,
                functionSignatures = functionSignatures.toList(),
                faults = faults.toList()
            )
        )

        return service
    }
}