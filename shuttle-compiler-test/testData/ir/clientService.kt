@file:OptIn(ShuttleGeneratedApi::class)

package test

import shuttle.annotation.ClientService
import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.client.invocable.Invocation
import shuttle.client.service.ClientServiceFactory
import shuttle.client.service.ServiceContainer

@Service(
    id = "test.TestService",
    functions = [Function("twice", Int::class, Int::class)]
)
interface TestService

@ClientService(TestService::class)
abstract class TestClientService

fun direct(client: ServiceContainer<out TestClientService.Provider>): Invocation<Int> =
    (client.services[TestClientService] as TestClientService.Impl).`twice$0`(5)

fun factory(): ClientServiceFactory<TestClientService> = TestClientService

fun service(provider: TestClientService.Provider): TestClientService = provider[TestClientService]
