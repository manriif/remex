package remex.client.service

import remex.client.ClientEnvironmentFactory
import remex.client.composite.ClientCompositeRegistrarImpl
import remex.client.fault.CatchableImpl
import remex.client.fault.ClientFaultRegistrarImpl
import remex.client.function.ClientFunctionRegistrarImpl
import remex.client.invocable.Invoker
import remex.client.toShortChecking
import remex.utils.closeable.UnsafeCloseableScope

internal class ClientServiceRegistrarImpl(
    private val services: MutableList<RegisteredService>,
    private val invoker: Invoker
) : ClientServiceRegistrar,
    UnsafeCloseableScope() {

    private val registeredServiceIds = mutableSetOf<String>()
    private var nextNamespaceId = 0

    override fun <Service, Stub> register(
        id: String,
        service: Service,
        factory: ClientStubFactory<Service, Stub>
    ): Stub = notClosed({ "Registrar is closed" }) {
        check(registeredServiceIds.add(id)) {
            "Service $id is already registered"
        }

        val namespace = nextNamespaceId++.toShortChecking {
            "Reached the maximum number of services"
        }

        val functions = mutableListOf<RegisteredFunction>()
        val faults = mutableListOf<CatchableImpl<*, *>>()
        val cases = mutableListOf<RegisteredCases>()
        val models = mutableListOf<RegisteredModel>()
        val composites = mutableListOf<RegisteredComposite>()

        val stub = UnsafeCloseableScope().use { scope ->
            factory.create(
                service,
                ClientEntryRegistrarsImpl(
                    functions = ClientFunctionRegistrarImpl(
                        invoker = invoker,
                        functions = functions,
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
                        registered = composites,
                        scope = scope
                    ),
                    cases = ClientCaseRegistrarImpl(
                        cases = cases,
                        scope = scope
                    ),
                    models = ClientModelRegistrarImpl(
                        models = models,
                        ordered = invoker.orderedModels,
                        scope = scope
                    )
                )
            )
        }

        services.add(
            RegisteredService(
                id = id,
                functions = functions.toList(),
                faults = faults.toList(),
                cases = cases.toList(),
                models = models.toList(),
                composites = composites.toList()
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