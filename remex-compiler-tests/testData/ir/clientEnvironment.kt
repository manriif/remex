package test

import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.Service
import remex.client.ClientEnvironmentFactory
import remex.client.dsl.BlockScope
import remex.reference.IntReference
import remex.client.stdlib.dsl.CountOneBits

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
context(environment: TestEnvironment, scope: BlockScope<*>)
fun program(value: IntReference): IntReference = value.CountOneBits()
