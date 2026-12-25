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
package remex.client

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import remex.client.invocable.Invoker
import remex.client.program.ProgramFactoryImpl
import remex.client.service.ClientServiceRegistrarImpl.Companion.create
import remex.client.session.SessionManager
import remex.transport.ClientTransport
import remex.utils.closeable.AtomicCloseableScope
import kotlin.coroutines.CoroutineContext

internal class RemexClientImpl<Services>(
    environment: ClientEnvironmentFactory<Services>,
    transport: ClientTransport,
    coroutineContext: CoroutineContext
) : RemexClient<Services>,
    AtomicCloseableScope() {

    private val coroutineScope = CoroutineScope(coroutineContext + SupervisorJob())
    private val invoker = Invoker(coroutineScope, this::sessions)
    private val sessions: SessionManager

    override val programs: ProgramFactoryImpl<Services>
    override val services: Services

    init {
        val registeredServices = buildList {
            services = environment.create(invoker, this)
        }

        programs = ProgramFactoryImpl(invoker, services)
        sessions = SessionManager(transport, registeredServices, coroutineScope)
    }

    override fun onClose() {
        coroutineScope.cancel("Client is closed")
        programs.close()
        invoker.close()
        sessions.close()
    }
}