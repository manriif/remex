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
@file:Suppress("unused")

package remex.tests.dependency.clock

import remex.annotation.ClientService
import remex.annotation.Fault
import remex.annotation.ServerService
import remex.annotation.Service
import remex.stdlib.IllegalArgumentException

// A fault of a dependency of the dependency, which reaches the dependent service through it.
@Fault
class ZoneUnknown(val zone: String) : IllegalArgumentException("Unknown zone $zone")

class ZoneUnknownException(val zone: String) :
    kotlin.IllegalArgumentException("Unknown zone $zone")

@Service(id = "test.ZoneService", faults = [ZoneUnknown::class])
interface ZoneService {

    fun offset(zone: String): Int
}

interface ZoneFaults : ZoneService.Faults {

    override fun zoneUnknown(throwable: Throwable): ZoneUnknown? =
        (throwable as? ZoneUnknownException)?.let { ZoneUnknown(it.zone) }

    override fun zoneUnknown(model: ZoneUnknown, cause: Throwable?): ZoneUnknownException =
        ZoneUnknownException(model.zone)
}

@ServerService(ZoneService::class)
class ZoneServerService : ZoneFaults {

    override fun offset(zone: String): Int = 0
}

@ClientService(ZoneService::class)
class ZoneClientService : ZoneFaults
