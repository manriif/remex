package test

import remex.annotation.ClientService
import remex.annotation.Model
import remex.annotation.ServerService
import remex.annotation.Service

// The twin of a model is a typed reference to it, so that the twin of a model that implements
// Comparable is a key that programs order.
@Model
class Version(val major: Int, val minor: Int) : Comparable<Version> {

    override fun compareTo(other: Version): Int =
        compareValuesBy(this, other, Version::major, Version::minor)
}

@Model
class Release(val version: Version, val name: String)

@Service(id = "test.OrderedService")
interface OrderedService {

    fun next(version: Version): Version

    fun describe(release: Release): String
}

// Both sides register the comparable model with what orders it: the server its order, from the
// values it reads back, the client the companion that describes its twin. The other model
// registers neither.
@ServerService(OrderedService::class)
class OrderedServerService {

    override fun next(version: Version): Version = Version(version.major, version.minor + 1)

    override fun describe(release: Release): String = release.name
}

@ClientService(OrderedService::class)
class OrderedClientService
