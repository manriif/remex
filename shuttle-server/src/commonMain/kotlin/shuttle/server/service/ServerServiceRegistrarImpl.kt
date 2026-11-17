package shuttle.server.service

import shuttle.server.ServerEnvironmentFactory
import shuttle.server.composite.ServerComposite
import shuttle.server.composite.ServerCompositeRegistrarImpl
import shuttle.server.fault.ServerFault
import shuttle.server.fault.ServerFaultRegistrarImpl
import shuttle.server.function.ServerFunction
import shuttle.server.function.ServerFunctionRegistrarImpl
import shuttle.stdlib.STDLIB_SERVICE
import shuttle.utils.closeable.UnsafeCloseableScope

internal class ServerServiceRegistrarImpl(private val services: MutableMap<String, ServerService>) :
    ServerServiceRegistrar,
    UnsafeCloseableScope() {

    override fun <Service> install(
        id: String,
        service: Service,
        factory: ServerServiceFactory<Service>
    ) = notClosed({ "Registrar is closed" }) {
        check(id !in services) {
            "Service $id is already registered"
        }

        val functions = mutableListOf<ServerFunction>()
        val faults = mutableListOf<ServerFault<*>>()
        val composites = mutableMapOf<Long, ServerComposite>()

        UnsafeCloseableScope().use { scope ->
            factory.install(
                registrars = ServerServiceRegistrarsImpl(
                    functions = ServerFunctionRegistrarImpl(
                        serviceId = id,
                        functions = functions,
                        scope = scope,
                    ),
                    faults = ServerFaultRegistrarImpl(
                        serviceId = id,
                        faults = faults,
                        scope = scope
                    ),
                    composites = ServerCompositeRegistrarImpl(
                        serviceId = id,
                        composites = composites,
                        scope = scope
                    )
                ),
                service = service
            )
        }

        faults.forEach { it.parent = parent(id, it, faults) }

        services[id] = ServerService(
            id = id,
            functions = functions.toList(),
            faults = faults.toList(),
            composites = composites.toMap()
        )
    }

    // The parent is in the same service, or in the stdlib service registered first.
    private fun parent(
        id: String,
        fault: ServerFault<*>,
        faults: List<ServerFault<*>>
    ): ServerFault<*>? {
        val model = fault.parentModel ?: return null
        val stdlib = services[STDLIB_SERVICE]?.faults.orEmpty()

        return faults.firstOrNull { it.model == model }
            ?: stdlib.firstOrNull { it.model == model }
            ?: error("The parent of fault ${fault.name} of service $id is not registered")
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        fun ServerEnvironmentFactory.install(
            services: MutableMap<String, ServerService>
        ): Map<String, ServerService> {
            ServerServiceRegistrarImpl(services).use { it.install() }
            return services.toMap()
        }
    }
}
