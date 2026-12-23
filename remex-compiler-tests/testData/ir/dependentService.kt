package test

import remex.annotation.ServerService
import remex.annotation.Service

@Service(id = "test.BaseService")
interface BaseService {

    fun base(): Int
}

@Service(id = "test.TestService", dependencies = [BaseService::class])
interface TestService {

    fun twice(value: Int): Int
}

@ServerService(BaseService::class)
class BaseServerService {

    override fun base(): Int = 1
}

// Registers the id of the service it depends on, whose faults its functions may raise too.
@ServerService(TestService::class, dependencies = [BaseServerService::class])
class TestServerService {

    override fun twice(value: Int): Int = value * 2
}
