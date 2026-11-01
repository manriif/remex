package shuttle.plugins.compiler

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrar
import shuttle.plugins.compiler.fir.adapter.AdapterCheckersExtension
import shuttle.plugins.compiler.fir.adapter.AdapterDeclarationExtension
import shuttle.plugins.compiler.fir.adapter.AdapterErrors
import shuttle.plugins.compiler.fir.adapter.AdapterSupertypeExtension
import shuttle.plugins.compiler.fir.environment.ClientEnvironmentDeclarationExtension
import shuttle.plugins.compiler.fir.environment.ClientEnvironmentSupertypeExtension
import shuttle.plugins.compiler.fir.environment.ServerEnvironmentDeclarationExtension
import shuttle.plugins.compiler.fir.environment.ServerEnvironmentSupertypeExtension
import shuttle.plugins.compiler.fir.service.ApiGeneration
import shuttle.plugins.compiler.fir.service.ClientServiceApiExtension
import shuttle.plugins.compiler.fir.service.ClientServiceDeclarationExtension
import shuttle.plugins.compiler.fir.service.ClientServiceErrors
import shuttle.plugins.compiler.fir.service.ClientServiceSupertypeExtension
import shuttle.plugins.compiler.fir.service.ServerServiceApiExtension
import shuttle.plugins.compiler.fir.service.ServerServiceDeclarationExtension
import shuttle.plugins.compiler.fir.service.ServerServiceSupertypeExtension
import shuttle.plugins.compiler.fir.service.ServiceErrors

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
internal class ShuttleFirExtensionRegistrar(private val generation: ApiGeneration?) :
    FirExtensionRegistrar() {

    override fun ExtensionRegistrarContext.configurePlugin() {
        +::AdapterDeclarationExtension
        +::AdapterSupertypeExtension
        +::AdapterCheckersExtension
        +::ClientServiceDeclarationExtension
        +::ClientServiceSupertypeExtension
        +::ClientEnvironmentDeclarationExtension
        +::ClientEnvironmentSupertypeExtension
        +::ServerServiceDeclarationExtension
        +::ServerServiceSupertypeExtension
        +::ServerEnvironmentDeclarationExtension
        +::ServerEnvironmentSupertypeExtension

        if (generation != null) {
            +{ session: FirSession -> ClientServiceApiExtension(session, generation) }
            +{ session: FirSession -> ServerServiceApiExtension(session, generation) }
        }

        registerDiagnosticContainers(AdapterErrors, ServiceErrors, ClientServiceErrors)
    }
}