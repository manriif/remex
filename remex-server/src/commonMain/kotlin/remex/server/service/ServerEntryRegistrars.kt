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

import remex.annotation.RemexGeneratedApi
import remex.server.composite.ServerCompositeRegistrar
import remex.server.fault.ServerFaultRegistrar
import remex.server.function.ServerFunctionRegistrar

/**
 * The registrars that a server service fills with its entries: its functions, faults, composites,
 * cases, models and dependencies.
 */
@RemexGeneratedApi
public interface ServerEntryRegistrars<Service> {

    /**
     * The registrar of the functions of the service.
     */
    public val functions: ServerFunctionRegistrar<Service>

    /**
     * The registrar of the faults of the service.
     */
    public val faults: ServerFaultRegistrar<Service>

    /**
     * The registrar of the composites of the service.
     */
    public val composites: ServerCompositeRegistrar

    /**
     * The registrar of the cases of the enums and sealed hierarchies the service crosses.
     */
    public val cases: ServerCaseRegistrar

    /**
     * The registrar of the fields of the models the service crosses.
     */
    public val models: ServerModelRegistrar

    /**
     * The registrar of the services the service depends on.
     */
    public val dependencies: ServerDependencyRegistrar
}
