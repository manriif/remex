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