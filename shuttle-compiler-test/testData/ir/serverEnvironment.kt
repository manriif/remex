package test

import shuttle.annotation.Function
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service

@Service(
    id = "test.TestService",
    functions = [Function("twice", Int::class, Int::class)]
)
interface TestService

@ServerService(TestService::class)
class TestServerService {

    override fun twice(value: Int): Int = value * 2
}

@ServerEnvironment(TestServerService::class)
interface TestEnvironment

fun environment(): shuttle.server.ServerEnvironmentFactory = TestEnvironment(TestServerService())
