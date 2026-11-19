package shuttle.client.service

import shuttle.client.ClientEnvironmentFactory
import shuttle.client.composite.ClientCompositeRegistrarImpl
import shuttle.client.fault.CatchableImpl
import shuttle.client.fault.ClientFaultRegistrarImpl
import shuttle.client.function.ClientFunctionRegistrarImpl
import shuttle.client.invocable.Invoker
import shuttle.internal.getAndIncrementChecking
import shuttle.utils.closeable.UnsafeCloseableScope

internal class ClientServiceRegistrarImpl(
    private val services: MutableList<RegisteredService>,
    private val invoker: Invoker
) : ClientServiceRegistrar,
    UnsafeCloseableScope() {

    private val registeredServiceIds = mutableSetOf<String>()
    private var nextNamespaceId: Short = 0

    override fun <Service, Stub> register(
        id: String,
        service: Service,
        factory: ClientServiceFactory<Service, Stub>
    ): Stub = notClosed({ "Registrar is closed" }) {
        check(registeredServiceIds.add(id)) {
            "Service $id is already registered"
        }

        val namespace = getAndIncrementChecking(::nextNamespaceId) {
            "Reached the maximum number of services"
        }

        val functionSignatures = mutableListOf<FunctionSignature>()
        val faults = mutableListOf<CatchableImpl<*, *>>()

        val stub = UnsafeCloseableScope().use { scope ->
            factory.create(
                service,
                ClientServiceRegistrarsImpl(
                    functions = ClientFunctionRegistrarImpl(
                        invoker = invoker,
                        signatures = functionSignatures,
                        namespace = namespace,
                        scope = scope,
                    ),
                    faults = ClientFaultRegistrarImpl(
                        faults = faults,
                        namespace = namespace,
                        scope = scope
                    ),
                    composites = ClientCompositeRegistrarImpl(
                        composites = invoker.composites,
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

        return stub
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        fun <Services> ClientEnvironmentFactory<Services>.create(
            invoker: Invoker,
            services: MutableList<RegisteredService>
        ): Services = ClientServiceRegistrarImpl(services, invoker).use { it.create() }
    }
}