package test

import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service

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

fun environment(): shuttle.server.ServerEnvironmentFactory<shuttle.transport.Connection> =
    TestEnvironment { TestServerService() }
