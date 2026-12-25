@file:Suppress("unused")

package remex.tests.ordering

import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.Model
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// A model with the order of its class: by its numbers, whatever its label.
@Model
class Version(val major: Int, val minor: Int, val label: String?) : Comparable<Version> {

    override fun compareTo(other: Version): Int =
        compareValuesBy(this, other, Version::major, Version::minor)
}

enum class Channel { Stable, Beta }

// An ordered model that holds another one. It orders by its version then by its name, not by its
// fields in order.
@Model
class Release(
    val name: String,
    val version: Version,
    val replaces: Version?,
    val channel: Channel,
    val tags: List<String>
) : Comparable<Release> {

    override fun compareTo(other: Release): Int =
        compareValuesBy(this, other, Release::version, Release::name)
}

// A comparable model that no service crosses.
@Model
class Stray(val weight: Int) : Comparable<Stray> {

    override fun compareTo(other: Stray): Int = weight.compareTo(other.weight)
}

@Model
class Versions(val first: Version, val second: Version)

@Model
class Strays(val first: Stray, val second: Stray)

@Model
class Compared(
    val order: Int,
    val less: Boolean,
    val lessOrEqual: Boolean,
    val greater: Boolean,
    val greaterOrEqual: Boolean,
    val equal: Boolean
)

@Model
class Ordered(
    val sorted: List<Version>,
    val descending: List<Version>,
    val newest: Version,
    val oldest: Version,
    val oldestOf: Version,
    val newestName: String,
    val byRelease: List<String>,
    val byVersion: List<String>,
    val byReplaced: List<String>,
    val byComparison: List<String>,
    val valuesOrder: Int
)

@Service(id = "test.OrderingService")
interface OrderingService {

    fun releases(): List<Release>
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

@ServerService(OrderingService::class)
class OrderingServerService {

    override fun releases(): List<Release> = listOf(
        Release("d", Version(2, 0, "rc"), Version(1, 10, null), Channel.Beta, listOf("rc")),
        Release("a", Version(1, 4, "old"), null, Channel.Stable, emptyList()),
        Release("c", Version(2, 0, null), Version(1, 4, "old"), Channel.Stable, listOf("lts")),
        Release("b", Version(1, 10, null), Version(1, 4, "old"), Channel.Stable, emptyList())
    )
}

@ServerEnvironment(OrderingServerService::class)
interface OrderingServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(OrderingService::class)
class OrderingClientService

@ClientEnvironment(OrderingClientService::class)
interface OrderingClientEnvironment
