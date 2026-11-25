package shuttle.compiler

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrar
import shuttle.compiler.fir.ShuttleCheckersExtension
import shuttle.compiler.fir.ShuttleErrors
import shuttle.compiler.fir.adapter.AdapterDeclarationExtension
import shuttle.compiler.fir.adapter.AdapterSupertypeExtension
import shuttle.compiler.fir.environment.ClientEnvironmentDeclarationExtension
import shuttle.compiler.fir.environment.ClientEnvironmentSupertypeExtension
import shuttle.compiler.fir.environment.ServerEnvironmentDeclarationExtension
import shuttle.compiler.fir.environment.ServerEnvironmentSupertypeExtension
import shuttle.compiler.fir.service.ClientServiceDeclarationExtension
import shuttle.compiler.fir.service.ClientServiceInlinesExtension
import shuttle.compiler.fir.service.ClientServiceSupertypeExtension
import shuttle.compiler.fir.service.ServerServiceDeclarationExtension
import shuttle.compiler.fir.service.ServerServiceSupertypeExtension
import shuttle.compiler.fir.service.ServiceCache
import shuttle.compiler.fir.service.ServiceDeclarationExtension
import shuttle.compiler.fir.service.api.ApiGeneration
import shuttle.compiler.fir.service.api.ClientServiceApiExtension

internal class ShuttleFirExtensionRegistrar(private val generation: ApiGeneration?) :
    FirExtensionRegistrar() {

    override fun ExtensionRegistrarContext.configurePlugin() {
        +::ServiceCache
        +::AdapterDeclarationExtension
        +::AdapterSupertypeExtension
        +::ShuttleCheckersExtension
        +::ServiceDeclarationExtension
        +::ClientServiceDeclarationExtension
        +::ClientServiceInlinesExtension
        +::ClientServiceSupertypeExtension
        +::ClientEnvironmentDeclarationExtension
        +::ClientEnvironmentSupertypeExtension
        +::ServerServiceDeclarationExtension
        +::ServerServiceSupertypeExtension
        +::ServerEnvironmentDeclarationExtension
        +::ServerEnvironmentSupertypeExtension

        if (generation != null) {
            +{ session: FirSession -> ClientServiceApiExtension(session, generation) }
        }

        registerDiagnosticContainers(ShuttleErrors)
    }
}