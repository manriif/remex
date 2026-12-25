package test

import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service

@Service(id = "test.TestService")
interface TestService {

    fun twice(value: Int): Int
}

@ServerService(TestService::class)
class TestServerService {

    override fun twice(value: Int): Int = value * 2
}

@ServerEnvironment(TestServerService::class)
interface TestEnvironment

fun environment(): remex.server.ServerEnvironmentDefinition<Unit> =
    TestEnvironment { TestServerService() }

@Service(id = "test.DependentService", dependencies = [TestService::class])
interface DependentService {

    fun thrice(value: Int): Int
}

@ServerService(DependentService::class, dependencies = [TestServerService::class])
class DependentServerService {

    override fun thrice(value: Int): Int = value * 3
}

// Takes the service it lists after the one that service depends on, so a trailing lambda gives
// the listed one.
@ServerEnvironment(DependentServerService::class)
interface DependentEnvironment

fun dependentEnvironment(): remex.server.ServerEnvironmentDefinition<Unit> =
    DependentEnvironment { DependentServerService() }
