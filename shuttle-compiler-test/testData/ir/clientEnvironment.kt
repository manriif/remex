package test

import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Service
import shuttle.client.ClientEnvironmentFactory
import shuttle.client.ShuttleClient
import shuttle.client.dsl.BlockScope
import shuttle.reference.IntReference
import shuttle.client.invocable.Invocation
import shuttle.client.service.countOneBits
import shuttle.client.service.dsl.CountOneBits

@Service(id = "test.TestService")
interface TestService {

    fun twice(value: Int): Int
}

@ClientService(TestService::class)
class TestClientService

@ClientEnvironment(TestClientService::class)
interface TestEnvironment

// The client service has no arguments, so the environment creates it.
fun factory(): ClientEnvironmentFactory<TestEnvironment> = TestEnvironment()

fun shared(service: TestClientService): ClientEnvironmentFactory<TestEnvironment> =
    TestEnvironment(testClientService = service)

// The core service is injected, its builtin types come with it.
fun direct(client: ShuttleClient<TestEnvironment>, value: Int): Invocation<Int> = client.countOneBits(value)

context(environment: TestEnvironment, scope: BlockScope<*>)
fun program(value: IntReference): IntReference = value.CountOneBits()
