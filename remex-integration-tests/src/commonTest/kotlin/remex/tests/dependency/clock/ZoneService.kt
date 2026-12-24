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
