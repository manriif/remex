/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.server.service

import remex.server.ServerEnvironmentDefinition
import remex.server.composite.RegisteredComposite
import remex.server.composite.ServerCompositeRegistrarImpl
import remex.server.fault.FaultBinding
import remex.server.fault.RegisteredFault
import remex.server.fault.ServerFaultRegistrarImpl
import remex.server.function.RegisteredFunction
import remex.server.function.ServerFunctionRegistrarImpl
import remex.server.stdlib.RegisteredStdlib
import remex.stdlib.STDLIB_SERVICE
import remex.utils.closeable.UnsafeCloseableScope

internal class ServerServiceRegistrarImpl<M>(
    private val services: MutableMap<String, EnvironmentService<M, *>>
) : ServerServiceRegistrar<M>,
    UnsafeCloseableScope() {

    override fun <Service> register(
        id: String,
        provide: (metadata: M) -> Service,
        definition: ServerServiceDefinition<Service>
    ) = notClosed({ "Registrar is closed" }) {
        check(id !in services && id != STDLIB_SERVICE) {
            "Service $id is already registered"
        }

        val service = buildService(id, definition, RegisteredStdlib.faults)
        services[id] = EnvironmentService(service, provide)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        /**
         * The services of an environment, by id. Each one finds its dependencies among them.
         */
        fun <M> ServerEnvironmentDefinition<M>.services(): Map<String, EnvironmentService<M, *>> {
            val services = buildMap<String, EnvironmentService<M, *>> {
                ServerServiceRegistrarImpl(this).use { it.registerServices() }
            }

            services.values.forEach { offered ->
                offered.service.dependencies.forEach { dependency ->
                    check(dependency in services || dependency == STDLIB_SERVICE) {
                        "Service ${offered.service.id} depends on the service $dependency, " +
                                "which the environment does not register"
                    }
                }
            }

            return services
        }

        /**
         * The tables of a service, built once. The parent of a fault is in the same service, or in
         * the stdlib service.
         */
        fun <S> buildService(
            id: String,
            definition: ServerServiceDefinition<S>,
            stdlib: List<RegisteredFault<*>>
        ): RegisteredService<S> {
            val functions = mutableListOf<RegisteredFunction<S>>()
            val faults = mutableListOf<RegisteredFault<*>>()
            val bindings = mutableListOf<FaultBinding<*, S>>()
            val composites = mutableMapOf<Long, RegisteredComposite>()
            val cases = mutableMapOf<Long, RegisteredCases>()
            val models = mutableMapOf<Long, RegisteredModel>()
            val dependencies = mutableSetOf<String>()

            UnsafeCloseableScope().use { scope ->
                definition.register(
                    registrars = ServerEntryRegistrarsImpl(
                        functions = ServerFunctionRegistrarImpl(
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
                        ),
                        cases = ServerCaseRegistrarImpl(
                            serviceId = id,
                            cases = cases,
                            scope = scope
                        ),
                        models = ServerModelRegistrarImpl(
                            serviceId = id,
                            models = models,
                            scope = scope
                        ),
                        dependencies = ServerDependencyRegistrarImpl(
                            dependencies = dependencies,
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

            return RegisteredService(
                id = id,
                functions = functions.toList(),
                faults = faults.toList(),
                bindings = bindings.toList(),
                composites = composites.toMap(),
                cases = cases.toMap(),
                models = models.toMap(),
                dependencies = dependencies.toList()
            )
        }
    }
}
