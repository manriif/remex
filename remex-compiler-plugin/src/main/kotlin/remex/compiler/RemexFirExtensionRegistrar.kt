package remex.compiler

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrar
import remex.compiler.fir.RemexCheckersExtension
import remex.compiler.fir.RemexErrors
import remex.compiler.fir.adapter.AdapterDeclarationExtension
import remex.compiler.fir.adapter.AdapterSupertypeExtension
import remex.compiler.fir.environment.ClientEnvironmentDeclarationExtension
import remex.compiler.fir.environment.ClientEnvironmentSupertypeExtension
import remex.compiler.fir.environment.ServerEnvironmentDeclarationExtension
import remex.compiler.fir.environment.ServerEnvironmentSupertypeExtension
import remex.compiler.fir.service.ClientServiceDeclarationExtension
import remex.compiler.fir.service.ClientServiceInlinesExtension
import remex.compiler.fir.service.ClientServiceSupertypeExtension
import remex.compiler.fir.service.ServerServiceDeclarationExtension
import remex.compiler.fir.service.ServerServiceSupertypeExtension
import remex.compiler.fir.service.ServiceCache
import remex.compiler.fir.service.ServiceDeclarationExtension
import remex.compiler.fir.service.api.ApiGeneration
import remex.compiler.fir.service.api.ClientServiceApiExtension

internal class RemexFirExtensionRegistrar(private val generation: ApiGeneration?) :
    FirExtensionRegistrar() {

    override fun ExtensionRegistrarContext.configurePlugin() {
        +::ServiceCache
        +::AdapterDeclarationExtension
        +::AdapterSupertypeExtension
        +::RemexCheckersExtension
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

        registerDiagnosticContainers(RemexErrors)
    }
}