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
package remex.tests.plan

import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service

@Service(id = "test.PlanService")
interface PlanService {

    fun open(name: String): String
}

// A service of a library, open so its owner overrides it.
@ServerService(PlanService::class)
open class PlanServerService {

    override fun open(name: String): String = name
}

// What an owner builds per connection over it, like a paywall.
class PaidPlanServerService(private val paid: Boolean) : PlanServerService() {

    override fun open(name: String): String {
        check(paid) { "Opening $name needs a paid plan" }
        return super.open(name)
    }
}

@ClientService(PlanService::class)
class PlanClientService

@ClientEnvironment(PlanClientService::class)
interface PlanClientEnvironment

@ServerEnvironment(PlanServerService::class)
interface PlanServerEnvironment
