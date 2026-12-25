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

import remex.client.service.ClientServiceRegistrar

/**
 * Creates the client services of an environment, for [RemexClient].
 *
 * The compiler plugin gives each `@ClientEnvironment` interface a companion that returns one, with
 * a parameter per client service, like `AppClientEnvironment()`. Pass that to [RemexClient] rather
 * than implementing this interface.
 *
 * @param Services the services of the environment
 */
public fun interface ClientEnvironmentFactory<Services> {

    /**
     * Registers each client service of the environment, and returns the services. The client calls
     * it once, when it is created.
     */
    public fun ClientServiceRegistrar.create(): Services
}
