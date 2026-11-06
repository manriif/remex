package test

import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.client.ClientEnvironmentFactory
import shuttle.client.ShuttleClient
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.reference.IntReference
import shuttle.client.invocable.Invocation
import shuttle.client.service.countOneBits
import shuttle.client.service.dsl.CountOneBits

@Service(
    id = "test.TestService",
    functions = [Function("twice", Int::class, Int::class)]
)
interface TestService

@ClientService(TestService::class)
abstract class TestClientService

@ClientEnvironment(TestClientService::class)
interface TestEnvironment

fun factory(): ClientEnvironmentFactory<TestEnvironment> = TestEnvironment

// The core service is injected, its builtin types come with it.
fun direct(client: ShuttleClient<TestEnvironment>, value: Int): Invocation<Int> = client.countOneBits(value)

context(environment: TestEnvironment, scope: BlockScope<*>)
fun program(value: IntReference): IntReference = value.CountOneBits()
