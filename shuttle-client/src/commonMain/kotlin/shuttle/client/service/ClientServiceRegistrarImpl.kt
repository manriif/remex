package shuttle.client.service

import shuttle.client.fault.FaultRegistrarImpl
import shuttle.client.function.FunctionRegistrarImpl
import shuttle.client.invocable.Invoker
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.closeable.UnsafeCloseableScope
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
        val faultSignatures = mutableListOf<NamedSignature>()

        val service = UnsafeCloseableScope().use { scope ->
            factory.create(
                ClientServiceRegistrarsImpl(
                    functions = FunctionRegistrarImpl(
                        idGenerator = idGenerator,
                        invoker = invoker,
                        signatures = functionSignatures,
                        namespace = namespace,
                        scope = scope,
                    ),
                    faults = FaultRegistrarImpl(
                        signatures = faultSignatures,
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
                faultSignatures = faultSignatures.toList()
            )
        )

        return service
    }
}