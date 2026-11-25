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
