@file:OptIn(ShuttleGeneratedApi::class)

package test

import shuttle.annotation.ClientService
import shuttle.annotation.Inline
import shuttle.annotation.Service
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.client.invocable.Invocation
import shuttle.client.service.ClientServiceFactory
import shuttle.client.dsl.BlockScope
import shuttle.client.service.ServiceContainer
import shuttle.reference.IntReference

@Service(id = "test.TestService")
interface TestService {

    fun twice(value: Int): Int

    @Inline
    fun Int.orZero(fallback: () -> Int): Int
}

// The client service overrides its inline functions without the generated API.
@ClientService(TestService::class)
class TestClientService {

    context(provider: Provider)
    override fun <R> BlockScope<R>.orZero(
        receiver: IntReference,
        fallback: BlockScope<R>.() -> IntReference
    ): IntReference = fallback()
}

fun direct(client: ServiceContainer<out TestClientService.Provider>): Invocation<Int> =
    client.services[TestClientService].`twice$72109b6f`(5)

fun factory(): ClientServiceFactory<TestClientService, TestClientService.Stub> =
    TestClientService

fun service(provider: TestClientService.Provider): TestClientService =
    provider[TestClientService].service
