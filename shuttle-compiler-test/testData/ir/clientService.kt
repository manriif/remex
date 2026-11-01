@file:OptIn(ShuttleGeneratedApi::class)

package test

import shuttle.annotation.ClientService
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.client.invocable.Invocation
import shuttle.client.service.ClientServiceFactory
import shuttle.client.service.ServiceContainer
import shuttle.service.IntService

@ClientService(IntService::class)
abstract class TestIntClientService

fun direct(client: ServiceContainer<out TestIntClientService.Provider>): Invocation<Int> =
    (client.services[TestIntClientService] as TestIntClientService.Impl).`countOneBits$0`(5)

fun factory(): ClientServiceFactory<TestIntClientService> = TestIntClientService

fun service(provider: TestIntClientService.Provider): TestIntClientService = provider[TestIntClientService]
