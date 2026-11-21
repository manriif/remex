package shuttle.server.service

import shuttle.server.ServerEnvironmentFactory
import shuttle.server.composite.ServerComposite
import shuttle.server.composite.ServerCompositeRegistrarImpl
import shuttle.server.fault.FaultBinding
import shuttle.server.fault.ServerFault
import shuttle.server.fault.ServerFaultRegistrarImpl
import shuttle.server.function.ServerFunctionRegistrarImpl
import shuttle.server.function.ServiceFunction
import shuttle.server.stdlib.StdlibServer
import shuttle.stdlib.STDLIB_SERVICE
import shuttle.transport.Connection
import shuttle.utils.closeable.UnsafeCloseableScope

internal class ServerServiceRegistrarImpl<C : Connection>(
    private val services: MutableMap<String, ServiceEntry<C, *>>
) : ServerServiceRegistrar<C>,
    UnsafeCloseableScope() {

    override fun <Service> install(
        id: String,
        provide: (connection: C) -> Service,
        factory: ServerServiceFactory<Service>
    ) = notClosed({ "Registrar is closed" }) {
        check(id !in services && id != STDLIB_SERVICE) {
            "Service $id is already registered"
        }

        services[id] = ServiceEntry(register(id, factory, StdlibServer.faults), provide)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        // The services of an environment, by id.
        fun <C : Connection> ServerEnvironmentFactory<C>.entries() =
            buildMap<String, ServiceEntry<C, *>> {
                ServerServiceRegistrarImpl(this).use { it.install() }
            }

        // The tables of a service, built once. The parent of a fault is in the same service, or in
        // the stdlib service.
        fun <S> register(
            id: String,
            factory: ServerServiceFactory<S>,
            stdlib: List<ServerFault<*>>
        ): ServerService<S> {
            val functions = mutableListOf<ServiceFunction<S>>()
            val faults = mutableListOf<ServerFault<*>>()
            val bindings = mutableListOf<FaultBinding<*, S>>()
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
                            bindings = bindings,
                            scope = scope
                        ),
                        composites = ServerCompositeRegistrarImpl(
                            serviceId = id,
                            composites = composites,
                            scope = scope
                        )
                    )
                )
            }

            faults.forEach { fault ->
                val model = fault.parentModel ?: return@forEach

                fault.parent = faults.firstOrNull { it.model == model }
                    ?: stdlib.firstOrNull { it.model == model }
                    ?: error("The parent of fault ${fault.name} of service $id is not registered")
            }

            return ServerService(
                id = id,
                functions = functions.toList(),
                faults = faults.toList(),
                bindings = bindings.toList(),
                composites = composites.toMap()
            )
        }
    }
}
