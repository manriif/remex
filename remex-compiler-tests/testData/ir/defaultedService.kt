package test

import remex.annotation.ServerService
import remex.annotation.Service

@Service(id = "test.DefaultedService")
interface DefaultedService {

    fun greet(name: String, greeting: String = "Hello", times: Int = 1): String
}

// The function is registered once more for each count of its last defaulted parameters that an
// older client may not know, which then take their defaults.
@ServerService(DefaultedService::class)
class DefaultedServerService {

    override fun greet(name: String, greeting: String, times: Int): String =
        "$greeting $name".repeat(times)
}
