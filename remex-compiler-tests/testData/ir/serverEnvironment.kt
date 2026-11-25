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

fun environment(): remex.server.ServerEnvironmentFactory<remex.transport.Connection> =
    TestEnvironment { TestServerService() }
